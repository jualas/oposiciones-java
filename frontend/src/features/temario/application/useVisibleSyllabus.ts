import { useState } from "react";
import { catchToMessage } from "../../../shared/api/errors";
import type { MemberGroup, SyllabusVisibleBlock } from "../../../shared/api/types";
import { loadMemberGroups, loadVisibleSyllabus } from "../data/temarioApi";

export function useVisibleSyllabus(token: string, setErr: (value: string | null) => void) {
  const [memberGroups, setMemberGroups] = useState<MemberGroup[] | null>(null);
  const [studentGroupId, setStudentGroupId] = useState("");
  const [visibleSyllabus, setVisibleSyllabus] = useState<SyllabusVisibleBlock[] | null>(null);

  const loadGroups = async () => {
    setErr(null);
    try {
      const g = await loadMemberGroups(token);
      setMemberGroups(g);
      if (g.length > 0 && !studentGroupId) {
        setStudentGroupId(String(g[0].group_id));
      }
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const loadVisible = async () => {
    setErr(null);
    const gid = studentGroupId.trim();
    if (!gid) return;
    try {
      const v = await loadVisibleSyllabus(token, gid);
      setVisibleSyllabus(v);
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  return {
    memberGroups,
    studentGroupId,
    setStudentGroupId,
    visibleSyllabus,
    loadGroups,
    loadVisible,
  };
}
