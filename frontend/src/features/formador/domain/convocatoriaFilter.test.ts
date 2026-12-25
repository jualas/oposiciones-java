import assert from "node:assert/strict";
import test from "node:test";
import {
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
