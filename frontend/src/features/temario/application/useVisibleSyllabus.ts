import { useCallback, useEffect, useState } from "react";
import { catchToMessage } from "../../../shared/api/errors";
import type { MemberGroup, SyllabusVisibleBlock } from "../../../shared/api/types";
import { loadMemberGroups, loadVisibleSyllabus } from "../data/temarioApi";

export function useVisibleSyllabus(token: string, setErr: (value: string | null) => void) {
  const [memberGroups, setMemberGroups] = useState<MemberGroup[] | null>(null);
  const [studentGroupId, setStudentGroupId] = useState("");
  const [visibleSyllabus, setVisibleSyllabus] = useState<SyllabusVisibleBlock[] | null>(null);

  const loadGroups = useCallback(async () => {
    setErr(null);
    try {
      const g = await loadMemberGroups(token);
      setMemberGroups(g);
      setStudentGroupId((prev) => prev || (g[0] ? String(g[0].group_id) : ""));
    } catch (e) {
      setErr(catchToMessage(e));
    }
  }, [token, setErr]);

  const loadVisible = useCallback(
    async (gidOverride?: string) => {
      setErr(null);
      const gid = (gidOverride ?? studentGroupId).trim();
      if (!gid) {
        setVisibleSyllabus(null);
        return;
      }
      try {
        const v = await loadVisibleSyllabus(token, gid);
        setVisibleSyllabus(v);
      } catch (e) {
        setErr(catchToMessage(e));
      }
    },
    [token, studentGroupId, setErr],
  );

  useEffect(() => {
    void loadGroups();
  }, [loadGroups]);

  useEffect(() => {
    if (studentGroupId) void loadVisible(studentGroupId);
  }, [studentGroupId, loadVisible]);

  return {
    memberGroups,
    studentGroupId,
    setStudentGroupId,
    visibleSyllabus,
    loadGroups,
    loadVisible,
  };
}

