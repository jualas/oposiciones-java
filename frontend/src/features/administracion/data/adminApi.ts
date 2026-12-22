import { api, contractUrl } from "../../../shared/api/client";
import type {
  AdminTrainerStatsGroup,
  CuerpoCatalog,
  CuerpoPreparar,
  EntitlementRow,
  ExamTrack,
} from "../../../shared/api/types";

export function loadExamTracks(token: string): Promise<ExamTrack[]> {
  return api<ExamTrack[]>(contractUrl("/api/exam-tracks"), { token });
}

export function loadCuerpos(token: string): Promise<CuerpoCatalog> {
  return api<CuerpoCatalog>(contractUrl("/api/admin/cuerpos"), { token });
}

export function prepararCuerpo(token: string, cuerpoId: string): Promise<CuerpoPreparar> {
  return api<CuerpoPreparar>(contractUrl("/api/admin/cuerpos/{cuerpo_id}/preparar", { cuerpo_id: cuerpoId }), {
    method: "POST",
    token,
  });
}

export function loadTrainerStats(token: string): Promise<AdminTrainerStatsGroup[]> {
  return api<AdminTrainerStatsGroup[]>(contractUrl("/api/admin/trainer-stats"), { token });
}

export function loadEntitlements(token: string): Promise<EntitlementRow[]> {
  return api<EntitlementRow[]>(contractUrl("/api/admin/entitlements"), { token });
}

export function createTrack(
  token: string,
  body: {
    slug: string;
    title: string;
    administration_level: string;
    is_published: boolean;
    profile_metadata: null;
  },
): Promise<unknown> {
  return api(contractUrl("/api/admin/exam-tracks"), {
    method: "POST",
    token,
    body: JSON.stringify(body),
  });
}

export function patchTrack(
  token: string,
  trackId: number,
  body: { title?: string; is_published?: boolean },
): Promise<ExamTrack> {
  return api<ExamTrack>(contractUrl("/api/admin/exam-tracks/{track_id}", { track_id: trackId }), {
    method: "PATCH",
    token,
    body: JSON.stringify(body),
  });
}

export function grantEntitlement(token: string, trainerEmail: string, trackId: number): Promise<unknown> {
  return api(contractUrl("/api/admin/entitlements"), {
    method: "POST",
    token,
    body: JSON.stringify({ trainer_email: trainerEmail, track_id: trackId }),
  });
}

export function revokeEntitlement(token: string, trainerId: number, trackId: number): Promise<void> {
  return api<void>(
    contractUrl("/api/admin/entitlements", {}, { trainer_id: trainerId, track_id: trackId }),
    { method: "DELETE", token },
  );
}
