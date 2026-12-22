import { useEffect, useMemo, useState } from "react";
import { catchToMessage } from "../../../shared/api/errors";
import type { GroupOwned, SyllabusItemOut, SyllabusOut, TrainerGroup } from "../../../shared/api/types";
import {
  TRAINER_FILTER_ALL,
  TRAINER_FILTER_NONE,
  collectConvocatoriaIdsFromTrainerDash,
  filterTrainerGroupsByConvocatoria,
} from "../domain/convocatoriaFilter";
import {
  createGroup,
  createItem,
  createSyllabus,
  loadItems,
  loadSyllabi,
  loadTrainerGroups,
  loadTrainerSummary,
  saveSchedule,
} from "../data/formadorApi";

export function useTrainer(token: string, setErr: (value: string | null) => void) {
  const [dash, setDash] = useState<TrainerGroup[] | null>(null);
  const [trainerGroups, setTrainerGroups] = useState<GroupOwned[] | null>(null);
  const [newGroupName, setNewGroupName] = useState("");
  const [syllabusGroupId, setSyllabusGroupId] = useState("");
  const [syllabi, setSyllabi] = useState<SyllabusOut[] | null>(null);
  const [newSyllabusTitle, setNewSyllabusTitle] = useState("");
  const [activeSyllabusId, setActiveSyllabusId] = useState("");
  const [newItemTitle, setNewItemTitle] = useState("");
  const [newItemBody, setNewItemBody] = useState("");
  const [items, setItems] = useState<SyllabusItemOut[] | null>(null);
  const [scheduleItemId, setScheduleItemId] = useState("");
  const [scheduleOpensLocal, setScheduleOpensLocal] = useState("");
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

  const loadDashboard = async () => {
    setErr(null);
    try {
      setDash(await loadTrainerSummary(token));
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const loadGroups = async () => {
    setErr(null);
    try {
      const g = await loadTrainerGroups(token);
      setTrainerGroups(g);
      if (g.length > 0 && !syllabusGroupId) {
        setSyllabusGroupId(String(g[0].id));
      }
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const createTrainerGroup = async () => {
    setErr(null);
    if (!newGroupName.trim()) return;
    try {
      await createGroup(token, newGroupName.trim());
      setNewGroupName("");
      await loadGroups();
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const listSyllabi = async () => {
    setErr(null);
    const gid = syllabusGroupId.trim();
    if (!gid) return;
    try {
      const s = await loadSyllabi(token, gid);
      setSyllabi(s);
      if (s.length > 0 && !activeSyllabusId) {
        setActiveSyllabusId(String(s[0].id));
      }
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
      await listSyllabi();
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const listItems = async () => {
    setErr(null);
    const sid = activeSyllabusId.trim();
    if (!sid) return;
    try {
      setItems(await loadItems(token, sid));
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
      await listItems();
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const schedule = async () => {
    setErr(null);
    const iid = scheduleItemId.trim();
    if (!iid || !scheduleOpensLocal) {
      setErr("Ítem y fecha de apertura");
      return;
    }
    const opensAt = new Date(scheduleOpensLocal).toISOString();
    try {
      await saveSchedule(token, iid, opensAt);
      setErr(null);
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  return {
    dash,
    trainerGroups,
    newGroupName,
    setNewGroupName,
    syllabusGroupId,
    setSyllabusGroupId,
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
    trainerConvocatoriaFilter,
    setTrainerConvocatoriaFilter,
    trainerConvocatoriaOptions,
    filteredTrainerDash,
    loadDashboard,
    loadGroups,
    createTrainerGroup,
    listSyllabi,
    addSyllabus,
    listItems,
    addItem,
    schedule,
  };
}
