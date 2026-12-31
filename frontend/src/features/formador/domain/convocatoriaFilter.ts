import type { OpositorConvocatoriaStage } from "../../../shared/api/types.js";

export const TRAINER_FILTER_ALL = "__all__";
export const TRAINER_FILTER_NONE = "__none__";

export type TrainerMember = {
  user_id: number;
  email: string;
  attempts_total: number;
  accuracy: number;
  convocatoria_id?: string | null;
  convocatoria_stage?: OpositorConvocatoriaStage | null;
  convocatoria_title?: string | null;
};

export type TrainerGroupView = {
  group_id: number;
  group_name: string;
  members: TrainerMember[];
  weak_articles: unknown[][];
};

export function collectConvocatoriaIdsFromTrainerDash(dash: TrainerGroupView[]): string[] {
  const s = new Set<string>();
  for (const g of dash) {
    for (const m of g.members) {
      if (m.convocatoria_id) s.add(m.convocatoria_id);
    }
  }
  return Array.from(s).sort();
}

export function memberMatchesTrainerConvocatoriaFilter(
  convocatoriaId: string | null | undefined,
  filter: string,
): boolean {
  if (filter === TRAINER_FILTER_ALL) return true;
  if (filter === TRAINER_FILTER_NONE) return !convocatoriaId;
  return convocatoriaId === filter;
}

export function filterTrainerGroupsByConvocatoria(
  groups: TrainerGroupView[],
  filter: string,
): TrainerGroupView[] {
  if (filter === TRAINER_FILTER_ALL) return groups;
  return groups
    .map((g) => ({
      ...g,
      members: g.members.filter((m) =>
        memberMatchesTrainerConvocatoriaFilter(m.convocatoria_id, filter),
      ),
    }))
    .filter((g) => g.members.length > 0);
}
