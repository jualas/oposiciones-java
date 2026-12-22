import { api, contractUrl } from "../../../shared/api/client";
import type {
  ExamTrack,
  GroupOwned,
  MembershipOut,
  SyllabusItemOut,
  SyllabusOut,
  TrainerGroup,
} from "../../../shared/api/types";

export function loadTrainerSummary(token: string): Promise<TrainerGroup[]> {
  return api<TrainerGroup[]>(contractUrl("/api/dashboard/trainer-summary"), { token });
}

export function loadTrainerGroups(token: string): Promise<GroupOwned[]> {
  return api<GroupOwned[]>(contractUrl("/api/groups"), { token });
}

export function loadTrainerTracks(token: string): Promise<ExamTrack[]> {
  return api<ExamTrack[]>(contractUrl("/api/exam-tracks"), { token });
}

export function createGroup(
  token: string,
  name: string,
  trackId: number | null = null,
): Promise<GroupOwned> {
  return api<GroupOwned>(contractUrl("/api/groups"), {
    method: "POST",
    token,
    body: JSON.stringify({ name, track_id: trackId }),
  });
}

export function loadGroupMembers(token: string, groupId: string): Promise<MembershipOut[]> {
  return api<MembershipOut[]>(contractUrl("/api/groups/{group_id}/members", { group_id: groupId }), {
    token,
  });
}

export function addGroupMember(
  token: string,
  groupId: string,
  userEmail: string,
): Promise<MembershipOut> {
  return api<MembershipOut>(contractUrl("/api/groups/{group_id}/members", { group_id: groupId }), {
    method: "POST",
    token,
    body: JSON.stringify({ user_email: userEmail }),
  });
}

export function loadSyllabi(token: string, groupId: string): Promise<SyllabusOut[]> {
  return api<SyllabusOut[]>(contractUrl("/api/groups/{group_id}/syllabi", { group_id: groupId }), {
    token,
  });
}

export function createSyllabus(token: string, groupId: string, title: string): Promise<unknown> {
  return api(contractUrl("/api/groups/{group_id}/syllabi", { group_id: groupId }), {
    method: "POST",
    token,
    body: JSON.stringify({ title, track_id: null }),
  });
}

export function loadItems(token: string, syllabusId: string): Promise<SyllabusItemOut[]> {
  return api<SyllabusItemOut[]>(
    contractUrl("/api/syllabi/{syllabus_id}/items", { syllabus_id: syllabusId }),
    { token },
  );
}

export function createItem(
  token: string,
  syllabusId: string,
  title: string,
  body: string | null,
): Promise<unknown> {
  return api(contractUrl("/api/syllabi/{syllabus_id}/items", { syllabus_id: syllabusId }), {
    method: "POST",
    token,
    body: JSON.stringify({ title, body, sort_order: 0 }),
  });
}

export function saveSchedule(token: string, itemId: string, opensAt: string): Promise<unknown> {
  return api(contractUrl("/api/syllabus-items/{item_id}/schedule", { item_id: itemId }), {
    method: "POST",
    token,
    body: JSON.stringify({ opens_at: opensAt }),
  });
}
