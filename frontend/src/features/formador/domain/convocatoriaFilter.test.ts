import assert from "node:assert/strict";
import test from "node:test";
import {
  buildConvocatoriaIcs,
  calculateExamScore,
  collectUrgentDeadlines,
  daysUntilDate,
  formatCountdown,
  formatDateRange,
  phaseProgressIndex,
  stageBadgeClass,
} from "../../../shared/convocatoriaMeta.js";
import {
  TRAINER_FILTER_NONE,
  collectConvocatoriaIdsFromTrainerDash,
  filterTrainerGroupsByConvocatoria,
} from "./convocatoriaFilter.js";

const dash = [
  {
    group_id: 1,
    group_name: "A",
    weak_articles: [],
    members: [
      { user_id: 1, email: "a@example.com", attempts_total: 1, accuracy: 1, convocatoria_id: "TAI-2" },
      { user_id: 2, email: "b@example.com", attempts_total: 0, accuracy: 0, convocatoria_id: null },
    ],
  },
];

test("recoge convocatorias declaradas y ordenadas", () => {
  assert.deepEqual(collectConvocatoriaIdsFromTrainerDash(dash), ["TAI-2"]);
});

test("el filtro sin declarar deja solo alumnos sin convocatoria", () => {
  const filtered = filterTrainerGroupsByConvocatoria(dash, TRAINER_FILTER_NONE);
  assert.equal(filtered.length, 1);
  assert.equal(filtered[0].members.length, 1);
  assert.equal(filtered[0].members[0].email, "b@example.com");
});

test("cuenta atrás y formato de fechas para hitos críticos", () => {
  assert.equal(daysUntilDate("2026-06-20", "2026-06-10"), 10);
  assert.equal(
    formatCountdown({ starts_at: "2026-06-01", ends_at: "2026-06-10" }, "2026-06-10"),
    "Hoy",
  );
  assert.equal(
    formatCountdown({ starts_at: "2026-06-11", ends_at: null }, "2026-06-10"),
    "Mañana",
  );
  assert.equal(
    formatCountdown({ starts_at: "2026-06-20", ends_at: null }, "2026-06-10"),
    "En 10 días",
  );
  assert.equal(formatDateRange("2026-06-01", "2026-06-20"), "01/06/2026 → 20/06/2026");
  assert.equal(formatDateRange("2026-09-15", null), "15/09/2026");
  assert.equal(phaseProgressIndex("examen_convocado"), 6);
  assert.equal(stageBadgeClass("admitido_definitivo"), "badge-success");
  assert.equal(stageBadgeClass("excluido"), "badge-danger");
});

test("recordatorios urgentes, calculadora de nota y exportación ICS", () => {
  const alerts = collectUrgentDeadlines(
    [
      {
        id: 1,
        stage: "instancia_presentada",
        convocatoria: {
          id: 10,
          track_id: 1,
          track_slug: "tai",
          track_title: "TAI",
          code: "tai-2026",
          title: "TAI 2026",
          year: 2026,
          turn: "libre",
          phase: "subsanacion",
          is_published: true,
          created_at: "2026-01-01T00:00:00",
          updated_at: "2026-01-01T00:00:00",
          milestones: [
            {
              id: 100,
              convocatoria_id: 10,
              kind: "fin_subsanacion",
              title: "Fin subsanación",
              starts_at: "2026-06-05",
              ends_at: "2026-06-15",
              is_critical: true,
              sort_order: 1,
            },
            {
              id: 101,
              convocatoria_id: 10,
              kind: "fecha_examen",
              title: "Examen lejano",
              starts_at: "2026-09-20",
              ends_at: null,
              is_critical: true,
              sort_order: 2,
            },
          ],
        },
      },
    ],
    "2026-06-10",
    14,
  );
  assert.equal(alerts.length, 1);
  assert.equal(alerts[0].milestoneTitle, "Fin subsanación");
  assert.equal(alerts[0].daysLeft, 5);

  const score = calculateExamScore({
    totalQuestions: 100,
    correct: 70,
    wrong: 15,
    maxScore: 50,
    penaltyRatio: 1 / 3,
    cutoffScore: 30,
  });
  assert.equal(score.blank, 15);
  assert.equal(score.netHits, 65);
  assert.equal(score.score, 32.5);
  assert.equal(score.passedCutoff, true);
  assert.equal(score.marginFromCutoff, 2.5);

  const ics = buildConvocatoriaIcs({
    code: "tai-2026",
    title: "TAI 2026",
    milestones: [
      {
        id: 100,
        convocatoria_id: 10,
        kind: "fecha_examen",
        title: "Examen oficial",
        starts_at: "2026-09-20",
        ends_at: null,
        is_critical: true,
        sort_order: 1,
      },
    ],
  }, new Date("2026-01-02T03:04:05.678Z"));
  assert.match(ics, /DTSTAMP:20260102T030405Z/);
  assert.match(ics, /BEGIN:VCALENDAR/);
  assert.match(ics, /DTSTART;VALUE=DATE:20260920/);
  assert.match(ics, /DTEND;VALUE=DATE:20260921/);
  assert.match(ics, /\[CRÍTICO\] Examen oficial/);
});
