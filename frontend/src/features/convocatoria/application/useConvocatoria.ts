import { useCallback, useEffect, useMemo, useState } from "react";
import { catchToMessage } from "../../../shared/api/errors";
import type {
  ConvocatoriaEvent,
  ConvocatoriaOut,
  OpositorConvocatoriaStage,
  TrackSyllabusDiffOut,
  User,
  UserConvocatoriaOut,
} from "../../../shared/api/types";
import { buildConvocatoriaIcs, collectUrgentDeadlines } from "../../../shared/convocatoriaMeta";
import {
  loadConvocatoriaHistory,
  loadConvocatorias,
  loadMyConvocatorias,
  loadTrackSyllabusDiff,
  saveConvocatoria,
  trackConvocatoria,
  untrackConvocatoria,
  updateMyConvocatoria,
} from "../data/convocatoriaApi";

export function useConvocatoria(
  token: string,
  me: User,
  setErr: (value: string | null) => void,
  refreshMe: () => Promise<void>,
) {
  const [catalog, setCatalog] = useState<ConvocatoriaOut[]>([]);
  const [tracked, setTracked] = useState<UserConvocatoriaOut[]>([]);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [addConvocatoriaId, setAddConvocatoriaId] = useState("");
  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [savedMsg, setSavedMsg] = useState<string | null>(null);

  // Campos editables de la convocatoria seguida seleccionada
  const [stageInput, setStageInput] = useState<OpositorConvocatoriaStage>("preparando");
  const [registrationRefInput, setRegistrationRefInput] = useState("");
  const [notesInput, setNotesInput] = useState("");
  const [checklistInput, setChecklistInput] = useState<Record<string, boolean>>({});
  const [newTaskLabel, setNewTaskLabel] = useState("");

  // Compatibilidad con identificador manual e historial
  const [convocatoriaInput, setConvocatoriaInput] = useState(me.convocatoria_id ?? "");
  const [convocatoriaHistory, setConvocatoriaHistory] = useState<ConvocatoriaEvent[] | null>(null);
  const [syllabusDiff, setSyllabusDiff] = useState<TrackSyllabusDiffOut | null>(null);

  useEffect(() => {
    setConvocatoriaInput(me.convocatoria_id ?? "");
  }, [me.convocatoria_id]);

  const loadAll = useCallback(async () => {
    setErr(null);
    setLoading(true);
    try {
      const [cat, mine, hist] = await Promise.all([
        loadConvocatorias(token),
        loadMyConvocatorias(token),
        loadConvocatoriaHistory(token),
      ]);
      setCatalog(cat);
      setTracked(mine);
      setConvocatoriaHistory(hist);
      setSelectedId((prev) => {
        if (prev !== null && mine.some((item) => item.id === prev)) return prev;
        return mine[0]?.id ?? null;
      });
    } catch (e) {
      setErr(catchToMessage(e));
    } finally {
      setLoading(false);
    }
  }, [token, setErr]);

  useEffect(() => {
    void loadAll();
  }, [loadAll]);

  const selected = useMemo(
    () => tracked.find((item) => item.id === selectedId) ?? tracked[0] ?? null,
    [tracked, selectedId],
  );

  const urgentDeadlines = useMemo(() => collectUrgentDeadlines(tracked), [tracked]);

  const selectedTrackId = selected?.convocatoria.track_id ?? null;
  useEffect(() => {
    if (!selectedTrackId) {
      setSyllabusDiff(null);
      return;
    }
    let cancelled = false;
    void loadTrackSyllabusDiff(token, selectedTrackId)
      .then((diff) => {
        if (!cancelled) setSyllabusDiff(diff);
      })
      .catch(() => {
        if (!cancelled) setSyllabusDiff(null);
      });
    return () => {
      cancelled = true;
    };
  }, [token, selectedTrackId]);

  const downloadSelectedIcs = () => {
    if (!selected || selected.convocatoria.milestones.length === 0) return;
    const content = buildConvocatoriaIcs(selected.convocatoria);
    const blob = new Blob([content], { type: "text/calendar;charset=utf-8" });
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");
    link.href = url;
    link.download = `${selected.convocatoria.code}.ics`;
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(url);
  };

  useEffect(() => {
    if (!selected) return;
    setStageInput(selected.stage);
    setRegistrationRefInput(selected.registration_ref ?? "");
    setNotesInput(selected.personal_notes ?? "");
    setChecklistInput({ ...(selected.checklist ?? {}) });
    setSavedMsg(null);
  }, [selected]);

  const availableToAdd = useMemo(() => {
    const trackedConvIds = new Set(tracked.map((t) => t.convocatoria_id));
    return catalog.filter((c) => !trackedConvIds.has(c.id));
  }, [catalog, tracked]);

  useEffect(() => {
    if (availableToAdd.length === 0) {
      setAddConvocatoriaId("");
    } else if (!availableToAdd.some((c) => String(c.id) === addConvocatoriaId)) {
      setAddConvocatoriaId(String(availableToAdd[0].id));
    }
  }, [availableToAdd, addConvocatoriaId]);

  const addSelectedFromCatalog = async () => {
    const idNum = Number(addConvocatoriaId);
    if (!Number.isInteger(idNum) || idNum <= 0) return;
    setErr(null);
    setSaving(true);
    try {
      const created = await trackConvocatoria(token, { convocatoria_id: idNum });
      await loadAll();
      await refreshMe();
      setSelectedId(created.id);
    } catch (e) {
      setErr(catchToMessage(e));
    } finally {
      setSaving(false);
    }
  };

  const makePrimary = async (trackingId: number) => {
    setErr(null);
    setSaving(true);
    try {
      await updateMyConvocatoria(token, trackingId, { is_primary: true });
      await loadAll();
      await refreshMe();
      setSelectedId(trackingId);
    } catch (e) {
      setErr(catchToMessage(e));
    } finally {
      setSaving(false);
    }
  };

  const toggleChecklistKey = async (key: string) => {
    if (!selected) return;
    const next = { ...checklistInput, [key]: !checklistInput[key] };
    setChecklistInput(next);
    setErr(null);
    try {
      const updated = await updateMyConvocatoria(token, selected.id, { checklist: next });
      setTracked((prev) => prev.map((item) => (item.id === updated.id ? updated : item)));
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const addCustomChecklistItem = async () => {
    if (!selected) return;
    const key = newTaskLabel.trim();
    if (!key) return;
    const next = { ...checklistInput, [key]: false };
    setChecklistInput(next);
    setNewTaskLabel("");
    setErr(null);
    try {
      const updated = await updateMyConvocatoria(token, selected.id, { checklist: next });
      setTracked((prev) => prev.map((item) => (item.id === updated.id ? updated : item)));
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const saveTrackingDetails = async () => {
    if (!selected) return;
    setErr(null);
    setSaving(true);
    setSavedMsg(null);
    try {
      const updated = await updateMyConvocatoria(token, selected.id, {
        stage: stageInput,
        registration_ref: registrationRefInput.trim(),
        personal_notes: notesInput.trim(),
        checklist: checklistInput,
      });
      setTracked((prev) => prev.map((item) => (item.id === updated.id ? updated : item)));
      setSavedMsg("Seguimiento guardado");
    } catch (e) {
      setErr(catchToMessage(e));
    } finally {
      setSaving(false);
    }
  };

  const removeTracking = async (trackingId: number) => {
    setErr(null);
    setSaving(true);
    try {
      await untrackConvocatoria(token, trackingId);
      await loadAll();
      await refreshMe();
    } catch (e) {
      setErr(catchToMessage(e));
    } finally {
      setSaving(false);
    }
  };

  const saveMyConvocatoria = async () => {
    setErr(null);
    try {
      const t = convocatoriaInput.trim();
      await saveConvocatoria(token, t || null);
      await refreshMe();
      await loadAll();
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  return {
    catalog,
    availableToAdd,
    tracked,
    selected,
    selectedId,
    setSelectedId,
    addConvocatoriaId,
    setAddConvocatoriaId,
    loading,
    saving,
    savedMsg,
    stageInput,
    setStageInput,
    registrationRefInput,
    setRegistrationRefInput,
    notesInput,
    setNotesInput,
    checklistInput,
    newTaskLabel,
    setNewTaskLabel,
    convocatoriaInput,
    setConvocatoriaInput,
    convocatoriaHistory,
    urgentDeadlines,
    syllabusDiff,
    downloadSelectedIcs,
    loadAll,
    addSelectedFromCatalog,
    makePrimary,
    toggleChecklistKey,
    addCustomChecklistItem,
    saveTrackingDetails,
    removeTracking,
    saveMyConvocatoria,
  };
}
