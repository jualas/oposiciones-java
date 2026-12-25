import type {
  ConvocatoriaMilestoneOut,
  ConvocatoriaPhase,
  ConvocatoriaTurn,
  MilestoneKind,
  OpositorConvocatoriaStage,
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
