import { api, contractUrl } from "../../../shared/api/client";
import type { MemberGroup, SyllabusVisibleBlock } from "../../../shared/api/types";

export function loadMemberGroups(token: string): Promise<MemberGroup[]> {
  return api<MemberGroup[]>(contractUrl("/api/me/member-groups"), { token });
}

export function loadVisibleSyllabus(token: string, groupId: string): Promise<SyllabusVisibleBlock[]> {
  return api<SyllabusVisibleBlock[]>(
    contractUrl("/api/groups/{group_id}/syllabus-visible", { group_id: groupId }),
    { token },
  );
}
