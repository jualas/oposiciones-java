import { api, contractUrl } from "../../../shared/api/client";
import type {
  ConvocatoriaCreate,
  ConvocatoriaEvent,
  ConvocatoriaMilestoneCreate,
  ConvocatoriaMilestoneOut,
  ConvocatoriaMilestoneUpdate,
  ConvocatoriaOut,
  ConvocatoriaUpdate,
  ExamTrack,
  TrackSyllabusDiffOut,
  User,
  UserConvocatoriaCreate,
  UserConvocatoriaOut,
  UserConvocatoriaUpdate,
} from "../../../shared/api/types";

export function saveConvocatoria(token: string, convocatoriaId: string | null): Promise<User> {
  return api<User>(contractUrl("/api/auth/me/convocatoria"), {
    method: "PATCH",
    token,
    body: JSON.stringify({ convocatoria_id: convocatoriaId }),
  });
}

export function loadConvocatoriaHistory(token: string): Promise<ConvocatoriaEvent[]> {
  return api<ConvocatoriaEvent[]>(contractUrl("/api/auth/me/convocatoria-history"), { token });
}

export function loadExamTracks(token: string): Promise<ExamTrack[]> {
  return api<ExamTrack[]>(contractUrl("/api/exam-tracks"), { token });
}

export function loadTrackSyllabusDiff(
  token: string,
  trackId: number,
): Promise<TrackSyllabusDiffOut> {
  return api<TrackSyllabusDiffOut>(
    contractUrl("/api/exam-tracks/{track_id}/syllabus-diff", { track_id: trackId }),
    { token },
  );
}

export function loadConvocatorias(
  token: string,
  options?: { trackId?: number; includeUnpublished?: boolean },
): Promise<ConvocatoriaOut[]> {
  const params = new URLSearchParams();
  if (options?.trackId !== undefined) params.set("track_id", String(options.trackId));
  if (options?.includeUnpublished) params.set("include_unpublished", "true");
  const qs = params.toString();
  const base = contractUrl("/api/convocatorias");
  return api<ConvocatoriaOut[]>(qs ? `${base}?${qs}` : base, { token });
}

export function loadMyConvocatorias(token: string): Promise<UserConvocatoriaOut[]> {
  return api<UserConvocatoriaOut[]>(contractUrl("/api/me/convocatorias"), { token });
}

export function trackConvocatoria(
  token: string,
  body: UserConvocatoriaCreate,
): Promise<UserConvocatoriaOut> {
  return api<UserConvocatoriaOut>(contractUrl("/api/me/convocatorias"), {
    method: "POST",
    token,
    body: JSON.stringify(body),
  });
}

export function updateMyConvocatoria(
  token: string,
  trackingId: number,
  body: UserConvocatoriaUpdate,
): Promise<UserConvocatoriaOut> {
  return api<UserConvocatoriaOut>(
    contractUrl("/api/me/convocatorias/{tracking_id}", { tracking_id: trackingId }),
    {
      method: "PATCH",
      token,
      body: JSON.stringify(body),
    },
  );
}

export function untrackConvocatoria(token: string, trackingId: number): Promise<void> {
  return api<void>(
    contractUrl("/api/me/convocatorias/{tracking_id}", { tracking_id: trackingId }),
    {
      method: "DELETE",
      token,
    },
  );
}

export function createAdminConvocatoria(
  token: string,
  body: ConvocatoriaCreate,
): Promise<ConvocatoriaOut> {
  return api<ConvocatoriaOut>(contractUrl("/api/admin/convocatorias"), {
    method: "POST",
    token,
    body: JSON.stringify(body),
  });
}

export function updateAdminConvocatoria(
  token: string,
  convocatoriaId: number,
  body: ConvocatoriaUpdate,
): Promise<ConvocatoriaOut> {
  return api<ConvocatoriaOut>(
    contractUrl("/api/admin/convocatorias/{convocatoria_id}", { convocatoria_id: convocatoriaId }),
    {
      method: "PATCH",
      token,
      body: JSON.stringify(body),
    },
  );
}

export function deleteAdminConvocatoria(token: string, convocatoriaId: number): Promise<void> {
  return api<void>(
    contractUrl("/api/admin/convocatorias/{convocatoria_id}", { convocatoria_id: convocatoriaId }),
    {
      method: "DELETE",
      token,
    },
  );
}

export function addAdminMilestone(
  token: string,
  convocatoriaId: number,
  body: ConvocatoriaMilestoneCreate,
): Promise<ConvocatoriaMilestoneOut> {
  return api<ConvocatoriaMilestoneOut>(
    contractUrl("/api/admin/convocatorias/{convocatoria_id}/milestones", {
      convocatoria_id: convocatoriaId,
    }),
    {
      method: "POST",
      token,
      body: JSON.stringify(body),
    },
  );
}

export function updateAdminMilestone(
  token: string,
  convocatoriaId: number,
  milestoneId: number,
  body: ConvocatoriaMilestoneUpdate,
): Promise<ConvocatoriaMilestoneOut> {
  return api<ConvocatoriaMilestoneOut>(
    contractUrl("/api/admin/convocatorias/{convocatoria_id}/milestones/{milestone_id}", {
      convocatoria_id: convocatoriaId,
      milestone_id: milestoneId,
    }),
    {
      method: "PATCH",
      token,
      body: JSON.stringify(body),
    },
  );
}

export function deleteAdminMilestone(
  token: string,
  convocatoriaId: number,
  milestoneId: number,
): Promise<void> {
  return api<void>(
    contractUrl("/api/admin/convocatorias/{convocatoria_id}/milestones/{milestone_id}", {
      convocatoria_id: convocatoriaId,
      milestone_id: milestoneId,
    }),
    {
      method: "DELETE",
      token,
    },
  );
}
