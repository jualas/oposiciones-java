import { useCallback, useEffect, useMemo, useState } from "react";
import { catchToMessage } from "../../../shared/api/errors";
import type {
  ExamTrack,
  GroupOwned,
  MembershipOut,
  SyllabusItemOut,
  SyllabusOut,
  TrainerGroup,
} from "../../../shared/api/types";
import {
  TRAINER_FILTER_ALL,
  TRAINER_FILTER_NONE,
  collectConvocatoriaIdsFromTrainerDash,
  filterTrainerGroupsByConvocatoria,
} from "../domain/convocatoriaFilter";
import {
  addGroupMember,
  createGroup,
  createItem,
  createSyllabus,
  loadGroupMembers,
  loadItems,
  loadSyllabi,
  loadTrainerGroups,
  loadTrainerSummary,
  loadTrainerTracks,
  saveSchedule,
} from "../data/formadorApi";

export type TrainerSection = "resumen" | "grupos" | "temario";

export function useTrainer(
  token: string,
  section: TrainerSection,
  setErr: (value: string | null) => void,
) {
  const [dash, setDash] = useState<TrainerGroup[] | null>(null);
  const [trainerGroups, setTrainerGroups] = useState<GroupOwned[] | null>(null);
  const [tracks, setTracks] = useState<ExamTrack[]>([]);
  const [newGroupName, setNewGroupName] = useState("");
  const [newGroupTrackId, setNewGroupTrackId] = useState("");
  const [syllabusGroupId, setSyllabusGroupId] = useState("");
  const [members, setMembers] = useState<MembershipOut[] | null>(null);
  const [newMemberEmail, setNewMemberEmail] = useState("");
  const [syllabi, setSyllabi] = useState<SyllabusOut[] | null>(null);
  const [newSyllabusTitle, setNewSyllabusTitle] = useState("");
  const [activeSyllabusId, setActiveSyllabusId] = useState("");
  const [newItemTitle, setNewItemTitle] = useState("");
  const [newItemBody, setNewItemBody] = useState("");
  const [items, setItems] = useState<SyllabusItemOut[] | null>(null);
  const [scheduleItemId, setScheduleItemId] = useState("");
  const [scheduleOpensLocal, setScheduleOpensLocal] = useState("");
  const [scheduleSavedMsg, setScheduleSavedMsg] = useState<string | null>(null);
  const [trainerConvocatoriaFilter, setTrainerConvocatoriaFilter] = useState(TRAINER_FILTER_ALL);

  const trainerConvocatoriaOptions = useMemo(
    () => (dash ? collectConvocatoriaIdsFromTrainerDash(dash) : []),
    [dash],
  );

  const filteredTrainerDash = useMemo(
    () => (dash ? filterTrainerGroupsByConvocatoria(dash, trainerConvocatoriaFilter) : null),
    [dash, trainerConvocatoriaFilter],
  );

  useEffect(() => {
    if (!dash || trainerConvocatoriaFilter === TRAINER_FILTER_ALL) return;
    if (trainerConvocatoriaFilter === TRAINER_FILTER_NONE) return;
    if (!trainerConvocatoriaOptions.includes(trainerConvocatoriaFilter)) {
      setTrainerConvocatoriaFilter(TRAINER_FILTER_ALL);
    }
  }, [dash, trainerConvocatoriaFilter, trainerConvocatoriaOptions]);

  const loadDashboard = useCallback(async () => {
    setErr(null);
    try {
      setDash(await loadTrainerSummary(token));
    } catch (e) {
      setErr(catchToMessage(e));
    }
  }, [token, setErr]);

  const loadGroups = useCallback(async () => {
    setErr(null);
    try {
      const g = await loadTrainerGroups(token);
      setTrainerGroups(g);
      setSyllabusGroupId((prev) => prev || (g[0] ? String(g[0].id) : ""));
    } catch (e) {
      setErr(catchToMessage(e));
    }
  }, [token, setErr]);

  const loadMembersForGroup = useCallback(
    async (gid: string) => {
      if (!gid) {
        setMembers(null);
        return;
      }
      setErr(null);
      try {
        setMembers(await loadGroupMembers(token, gid));
      } catch (e) {
        setErr(catchToMessage(e));
      }
    },
    [token, setErr],
  );

  const listSyllabi = useCallback(
    async (gidOverride?: string) => {
      setErr(null);
      const gid = (gidOverride ?? syllabusGroupId).trim();
      if (!gid) {
        setSyllabi(null);
        setActiveSyllabusId("");
        return;
      }
      try {
        const s = await loadSyllabi(token, gid);
        setSyllabi(s);
        setActiveSyllabusId((prev) =>
          s.some((item) => String(item.id) === prev) ? prev : s[0] ? String(s[0].id) : "",
        );
      } catch (e) {
        setErr(catchToMessage(e));
      }
    },
    [token, syllabusGroupId, setErr],
  );

  const listItems = useCallback(
    async (sidOverride?: string) => {
      setErr(null);
      const sid = (sidOverride ?? activeSyllabusId).trim();
      if (!sid) {
        setItems(null);
        return;
      }
      try {
        const rows = await loadItems(token, sid);
        setItems(rows);
        setScheduleItemId((prev) =>
          rows.some((it) => String(it.id) === prev) ? prev : rows[0] ? String(rows[0].id) : "",
        );
      } catch (e) {
        setErr(catchToMessage(e));
      }
    },
    [token, activeSyllabusId, setErr],
  );

  useEffect(() => {
    if (section === "resumen" && !dash) void loadDashboard();
    if ((section === "grupos" || section === "temario") && !trainerGroups) {
      void loadGroups();
      void loadTrainerTracks(token)
        .then(setTracks)
        .catch(() => undefined);
    }
  }, [section, dash, trainerGroups, token, loadDashboard, loadGroups]);

  useEffect(() => {
    if (section === "grupos" && syllabusGroupId) {
      void loadMembersForGroup(syllabusGroupId);
    }
    if (section === "temario" && syllabusGroupId) {
      void listSyllabi(syllabusGroupId);
    }
  }, [section, syllabusGroupId, loadMembersForGroup, listSyllabi]);

  useEffect(() => {
    if (section === "temario" && activeSyllabusId) {
      void listItems(activeSyllabusId);
    }
  }, [section, activeSyllabusId, listItems]);

  const createTrainerGroup = async () => {
    setErr(null);
    if (!newGroupName.trim()) return;
    try {
      const created = await createGroup(
        token,
        newGroupName.trim(),
        newGroupTrackId ? Number(newGroupTrackId) : null,
      );
      setNewGroupName("");
      setNewGroupTrackId("");
      await loadGroups();
      setSyllabusGroupId(String(created.id));
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const inviteMember = async () => {
    setErr(null);
    const gid = syllabusGroupId.trim();
    const email = newMemberEmail.trim();
    if (!gid || !email) return;
    try {
      await addGroupMember(token, gid, email);
      setNewMemberEmail("");
      await loadMembersForGroup(gid);
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const addSyllabus = async () => {
    setErr(null);
    const gid = syllabusGroupId.trim();
    if (!gid || !newSyllabusTitle.trim()) return;
    try {
      await createSyllabus(token, gid, newSyllabusTitle.trim());
      setNewSyllabusTitle("");
      await listSyllabi(gid);
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const addItem = async () => {
    setErr(null);
    const sid = activeSyllabusId.trim();
    if (!sid || !newItemTitle.trim()) return;
    try {
      await createItem(token, sid, newItemTitle.trim(), newItemBody.trim() || null);
      setNewItemTitle("");
      setNewItemBody("");
      await listItems(sid);
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const schedule = async () => {
    setErr(null);
    setScheduleSavedMsg(null);
    const iid = scheduleItemId.trim();
    if (!iid || !scheduleOpensLocal) {
      setErr("Selecciona tema y fecha de apertura");
      return;
    }
    const opensAt = new Date(scheduleOpensLocal).toISOString();
    try {
      await saveSchedule(token, iid, opensAt);
      setScheduleSavedMsg("Apertura programada correctamente.");
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  return {
    dash,
    trainerGroups,
    tracks,
    newGroupName,
    setNewGroupName,
    newGroupTrackId,
    setNewGroupTrackId,
    syllabusGroupId,
    setSyllabusGroupId,
    members,
    newMemberEmail,
    setNewMemberEmail,
    syllabi,
    newSyllabusTitle,
    setNewSyllabusTitle,
    activeSyllabusId,
    setActiveSyllabusId,
    newItemTitle,
    setNewItemTitle,
    newItemBody,
    setNewItemBody,
    items,
    scheduleItemId,
    setScheduleItemId,
    scheduleOpensLocal,
    setScheduleOpensLocal,
    scheduleSavedMsg,
    trainerConvocatoriaFilter,
    setTrainerConvocatoriaFilter,
    trainerConvocatoriaOptions,
    filteredTrainerDash,
    loadDashboard,
    loadGroups,
    createTrainerGroup,
    inviteMember,
    listSyllabi,
    addSyllabus,
    listItems,
    addItem,
    schedule,
  };
}

