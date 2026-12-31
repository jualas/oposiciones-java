import type {
  ConvocatoriaMilestoneOut,
  ConvocatoriaOut,
  ConvocatoriaPhase,
  ConvocatoriaTurn,
  MilestoneKind,
  OpositorConvocatoriaStage,
  UserConvocatoriaOut,
} from "./api/types.js";

export const PHASE_ORDER: readonly ConvocatoriaPhase[] = [
  "anunciada",
  "instancias_abiertas",
  "instancias_cerradas",
  "admitidos_provisionales",
  "subsanacion",
  "admitidos_definitivos",
  "examen_convocado",
  "resultados_provisionales",
  "resultados_definitivos",
  "finalizada",
];

export const PHASE_LABELS: Record<ConvocatoriaPhase, string> = {
  anunciada: "Anunciada",
  instancias_abiertas: "Instancias abiertas",
  instancias_cerradas: "Instancias cerradas",
  admitidos_provisionales: "Admitidos provisionales",
  subsanacion: "Subsanación",
  admitidos_definitivos: "Admitidos definitivos",
  examen_convocado: "Examen convocado",
  resultados_provisionales: "Resultados provisionales",
  resultados_definitivos: "Resultados definitivos",
  finalizada: "Finalizada",
};

export const TURN_LABELS: Record<ConvocatoriaTurn, string> = {
  libre: "Ingreso libre",
  promocion_interna: "Promoción interna",
  estabilizacion: "Estabilización",
  discapacidad: "Cupo discapacidad",
  otro: "Otro",
};

export const MILESTONE_KIND_LABELS: Record<MilestoneKind, string> = {
  publicacion_boe: "Publicación BOE",
  inicio_instancias: "Inicio instancias",
  fin_instancias: "Fin plazo instancias",
  admitidos_provisionales: "Lista provisional admitidos",
  fin_subsanacion: "Fin plazo subsanación",
  admitidos_definitivos: "Lista definitiva admitidos",
  fecha_examen: "Fecha de examen",
  plantilla_provisional: "Plantilla provisional",
  resultados_provisionales: "Resultados provisionales",
  resultados_definitivos: "Resultados definitivos",
  otro: "Otro hito",
};

export const STAGE_ORDER: readonly OpositorConvocatoriaStage[] = [
  "preparando",
  "instancia_presentada",
  "admitido_provisional",
  "subsanando",
  "admitido_definitivo",
  "excluido",
  "presentado",
  "aprobado",
  "en_bolsa",
  "descartada",
];

export const STAGE_LABELS: Record<OpositorConvocatoriaStage, string> = {
  preparando: "Preparando",
  instancia_presentada: "Instancia presentada",
  admitido_provisional: "Admitido provisional",
  subsanando: "En subsanación",
  admitido_definitivo: "Admitido definitivo",
  excluido: "Excluido",
  presentado: "Presentado a examen",
  aprobado: "Aprobado",
  en_bolsa: "En bolsa",
  descartada: "Descartada",
};

export const DEFAULT_CHECKLIST_ITEMS: ReadonlyArray<{ key: string; label: string }> = [
  { key: "bases_revisadas", label: "Bases y requisitos revisados" },
  { key: "instancia_registrada", label: "Instancia presentada en sede" },
  { key: "tasas_pagadas", label: "Tasas abonadas o exención acreditada" },
  { key: "admitidos_comprobados", label: "Comprobado en lista provisional" },
  { key: "subsanacion_resuelta", label: "Subsanación resuelta (si aplica)" },
  { key: "aula_comprobada", label: "Fecha, sede y aula de examen confirmadas" },
];

export function stageBadgeClass(stage: OpositorConvocatoriaStage | null | undefined): string {
  if (!stage) return "badge-muted";
  switch (stage) {
    case "aprobado":
    case "admitido_definitivo":
      return "badge-success";
    case "subsanando":
    case "instancia_presentada":
    case "admitido_provisional":
      return "badge-warn";
    case "excluido":
      return "badge-danger";
    case "presentado":
    case "en_bolsa":
    case "preparando":
      return "badge-role";
    default:
      return "badge-muted";
  }
}

export function phaseProgressIndex(phase: ConvocatoriaPhase): number {
  const idx = PHASE_ORDER.indexOf(phase);
  return idx < 0 ? 0 : idx;
}

export function daysUntilDate(isoDate: string | null | undefined, todayIso?: string): number | null {
  if (!isoDate) return null;
  const target = parseUtcDate(isoDate);
  if (target === null) return null;
  const base = todayIso ? parseUtcDate(todayIso) : todayUtcMillis();
  if (base === null) return null;
  return Math.round((target - base) / 86_400_000);
}

export function formatCountdown(
  milestone: Pick<ConvocatoriaMilestoneOut, "starts_at" | "ends_at"> | null | undefined,
  todayIso?: string,
): string | null {
  if (!milestone) return null;
  const deadline = milestone.ends_at ?? milestone.starts_at;
  const days = daysUntilDate(deadline, todayIso);
  if (days === null) return null;
  if (days === 0) return "Hoy";
  if (days === 1) return "Mañana";
  if (days > 1) return `En ${days} días`;
  if (days === -1) return "Ayer";
  return `Hace ${Math.abs(days)} días`;
}

export function formatDateRange(
  startsAt: string | null | undefined,
  endsAt: string | null | undefined,
): string {
  if (startsAt && endsAt && startsAt !== endsAt) {
    return `${formatIsoDate(startsAt)} → ${formatIsoDate(endsAt)}`;
  }
  const single = endsAt ?? startsAt;
  return single ? formatIsoDate(single) : "Fecha por confirmar";
}

function formatIsoDate(iso: string): string {
  const parts = iso.split("-");
  if (parts.length !== 3) return iso;
  return `${parts[2]}/${parts[1]}/${parts[0]}`;
}

function parseUtcDate(iso: string): number | null {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(iso.trim());
  if (!match) return null;
  return Date.UTC(Number(match[1]), Number(match[2]) - 1, Number(match[3]));
}

function todayUtcMillis(): number {
  const now = new Date();
  return Date.UTC(now.getFullYear(), now.getMonth(), now.getDate());
}

export interface UrgentDeadline {
  trackingId: number;
  convocatoriaTitle: string;
  milestoneId: number;
  milestoneTitle: string;
  deadlineIso: string;
  daysLeft: number;
  countdownLabel: string;
}

export function collectUrgentDeadlines(
  tracked: ReadonlyArray<Pick<UserConvocatoriaOut, "id" | "stage" | "convocatoria">>,
  todayIso?: string,
  windowDays = 14,
): UrgentDeadline[] {
  const alerts: UrgentDeadline[] = [];
  for (const item of tracked) {
    if (item.stage === "descartada" || item.stage === "aprobado") continue;
    for (const ms of item.convocatoria.milestones) {
      if (!ms.is_critical) continue;
      const deadlineIso = ms.ends_at ?? ms.starts_at;
      const daysLeft = daysUntilDate(deadlineIso, todayIso);
      if (daysLeft === null || daysLeft < 0 || daysLeft > windowDays || !deadlineIso) continue;
      alerts.push({
        trackingId: item.id,
        convocatoriaTitle: item.convocatoria.title,
        milestoneId: ms.id,
        milestoneTitle: ms.title,
        deadlineIso,
        daysLeft,
        countdownLabel: formatCountdown(ms, todayIso) ?? "",
      });
    }
  }
  return alerts.sort((a, b) => a.daysLeft - b.daysLeft || a.milestoneId - b.milestoneId);
}

export interface ExamScoreInput {
  totalQuestions: number;
  correct: number;
  wrong: number;
  maxScore: number;
  penaltyRatio: number; // p. ej. 1/3, 1/4, 0
  cutoffScore?: number | null;
}

export interface ExamScoreResult {
  blank: number;
  netHits: number;
  score: number;
  percentage: number;
  passedCutoff: boolean | null;
  marginFromCutoff: number | null;
}

export function calculateExamScore(input: ExamScoreInput): ExamScoreResult {
  const total = Math.max(1, Math.floor(input.totalQuestions));
  const correct = Math.max(0, Math.min(total, Math.floor(input.correct)));
  const wrong = Math.max(0, Math.min(total - correct, Math.floor(input.wrong)));
  const blank = Math.max(0, total - correct - wrong);
  const penalty = Math.max(0, input.penaltyRatio);
  const maxScore = Math.max(1, input.maxScore);
  const netHits = Math.max(0, correct - wrong * penalty);
  const rawScore = (netHits / total) * maxScore;
  const score = Math.round(rawScore * 100) / 100;
  const percentage = Math.round((netHits / total) * 10_000) / 100;
  const hasCutoff = input.cutoffScore !== null && input.cutoffScore !== undefined && Number.isFinite(input.cutoffScore);
  const marginFromCutoff = hasCutoff
    ? Math.round((score - (input.cutoffScore as number)) * 100) / 100
    : null;
  const passedCutoff = marginFromCutoff === null ? null : marginFromCutoff >= 0;
  return {
    blank,
    netHits: Math.round(netHits * 100) / 100,
    score,
    percentage,
    passedCutoff,
    marginFromCutoff,
  };
}

export function buildConvocatoriaIcs(
  conv: Pick<ConvocatoriaOut, "code" | "title" | "milestones">,
  now: Date = new Date(),
): string {
  // Obligatorio en cada evento (RFC 5545): AAAAMMDDTHHMMSSZ.
  const stamp = `${now.toISOString().slice(0, 19).replace(/[-:]/g, "")}Z`;
  const lines = [
    "BEGIN:VCALENDAR",
    "VERSION:2.0",
    "PRODID:-//Oposiciones//Calendario Convocatorias//ES",
    "CALSCALE:GREGORIAN",
  ];
  for (const ms of conv.milestones) {
    const start = ms.starts_at ?? ms.ends_at;
    const end = ms.ends_at ?? ms.starts_at;
    if (!start || !end) continue;
    const dtStart = start.replaceAll("-", "");
    const dtEndExclusive = addDaysCompact(end, 1);
    const summary = escapeIcs(`${ms.is_critical ? "[CRÍTICO] " : ""}${ms.title} — ${conv.title}`);
    const descParts = [MILESTONE_KIND_LABELS[ms.kind]];
    if (ms.notes) descParts.push(ms.notes);
    if (ms.official_url) descParts.push(ms.official_url);
    lines.push(
      "BEGIN:VEVENT",
      `UID:conv-${conv.code}-ms-${ms.id}@oposiciones.local`,
      `DTSTAMP:${stamp}`,
      `DTSTART;VALUE=DATE:${dtStart}`,
      `DTEND;VALUE=DATE:${dtEndExclusive}`,
      `SUMMARY:${summary}`,
      `DESCRIPTION:${escapeIcs(descParts.join(" · "))}`,
      "END:VEVENT",
    );
  }
  lines.push("END:VCALENDAR");
  return `${lines.join("\r\n")}\r\n`;
}

function addDaysCompact(iso: string, deltaDays: number): string {
  const ms = parseUtcDate(iso);
  if (ms === null) return iso.replaceAll("-", "");
  const d = new Date(ms + deltaDays * 86_400_000);
  const y = String(d.getUTCFullYear()).padStart(4, "0");
  const m = String(d.getUTCMonth() + 1).padStart(2, "0");
  const day = String(d.getUTCDate()).padStart(2, "0");
  return `${y}${m}${day}`;
}

function escapeIcs(text: string): string {
  return text.replaceAll("\\", "\\\\").replaceAll(";", "\\;").replaceAll(",", "\\,").replaceAll("\n", "\\n");
}
