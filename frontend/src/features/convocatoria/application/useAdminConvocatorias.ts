import { useCallback, useEffect, useMemo, useState } from "react";
import { catchToMessage } from "../../../shared/api/errors";
import type {
  ConvocatoriaOut,
  ConvocatoriaPhase,
  ConvocatoriaTurn,
  ExamTrack,
  MilestoneKind,
} from "../../../shared/api/types";
import {
  addAdminMilestone,
  createAdminConvocatoria,
  deleteAdminConvocatoria,
  deleteAdminMilestone,
  loadConvocatorias,
  loadExamTracks,
  updateAdminConvocatoria,
} from "../data/convocatoriaApi";

export function useAdminConvocatorias(
  token: string,
  setErr: (value: string | null) => void,
) {
  const [tracks, setTracks] = useState<ExamTrack[]>([]);
  const [convocatorias, setConvocatorias] = useState<ConvocatoriaOut[]>([]);
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [loading, setLoading] = useState(false);
  const [busy, setBusy] = useState(false);
  const [savedMsg, setSavedMsg] = useState<string | null>(null);

  // Alta de convocatoria
  const [newTrackId, setNewTrackId] = useState("");
  const [newCode, setNewCode] = useState("");
  const [newTitle, setNewTitle] = useState("");
  const [newYear, setNewYear] = useState(String(new Date().getFullYear()));
  const [newTurn, setNewTurn] = useState<ConvocatoriaTurn>("libre");
  const [newSeats, setNewSeats] = useState("");
  const [newPhase, setNewPhase] = useState<ConvocatoriaPhase>("anunciada");
  const [newBoeId, setNewBoeId] = useState("");
  const [newBoeUrl, setNewBoeUrl] = useState("");
  const [newPortalUrl, setNewPortalUrl] = useState("");
  const [newPublished, setNewPublished] = useState(true);

  // Edición de la seleccionada
  const [editTitle, setEditTitle] = useState("");
  const [editPhase, setEditPhase] = useState<ConvocatoriaPhase>("anunciada");
  const [editTurn, setEditTurn] = useState<ConvocatoriaTurn>("libre");
  const [editSeats, setEditSeats] = useState("");
  const [editBoeId, setEditBoeId] = useState("");
  const [editBoeUrl, setEditBoeUrl] = useState("");
  const [editPortalUrl, setEditPortalUrl] = useState("");
  const [editPublished, setEditPublished] = useState(true);

  // Nuevo hito para la seleccionada
  const [msKind, setMsKind] = useState<MilestoneKind>("fin_instancias");
  const [msTitle, setMsTitle] = useState("");
  const [msStartsAt, setMsStartsAt] = useState("");
  const [msEndsAt, setMsEndsAt] = useState("");
  const [msCritical, setMsCritical] = useState(true);
  const [msOfficialUrl, setMsOfficialUrl] = useState("");
  const [msNotes, setMsNotes] = useState("");

  const loadAll = useCallback(async () => {
    setErr(null);
    setLoading(true);
    try {
      const [tr, convs] = await Promise.all([
        loadExamTracks(token),
        loadConvocatorias(token, { includeUnpublished: true }),
      ]);
      setTracks(tr);
      setConvocatorias(convs);
      setNewTrackId((prev) => prev || (tr[0] ? String(tr[0].id) : ""));
      setSelectedId((prev) => {
        if (prev !== null && convs.some((c) => c.id === prev)) return prev;
        return convs[0]?.id ?? null;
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
    () => convocatorias.find((c) => c.id === selectedId) ?? convocatorias[0] ?? null,
    [convocatorias, selectedId],
  );

  useEffect(() => {
    if (!selected) return;
    setEditTitle(selected.title);
    setEditPhase(selected.phase);
    setEditTurn(selected.turn);
    setEditSeats(selected.seats !== null && selected.seats !== undefined ? String(selected.seats) : "");
    setEditBoeId(selected.boe_id ?? "");
    setEditBoeUrl(selected.boe_url ?? "");
    setEditPortalUrl(selected.portal_url ?? "");
    setEditPublished(selected.is_published);
    setSavedMsg(null);
  }, [selected]);

  const createConvocatoria = async () => {
    const trackIdNum = Number(newTrackId);
    const yearNum = Number(newYear);
    if (!Number.isInteger(trackIdNum) || trackIdNum <= 0) {
      setErr("Selecciona un itinerario para la convocatoria");
      return;
    }
    if (!newCode.trim() || !newTitle.trim()) {
      setErr("Indica código y título de la convocatoria");
      return;
    }
    if (!Number.isInteger(yearNum) || yearNum < 2000 || yearNum > 2100) {
      setErr("Indica un año válido (2000–2100)");
      return;
    }
    const seatsNum = newSeats.trim() === "" ? null : Number(newSeats);
    if (seatsNum !== null && (!Number.isInteger(seatsNum) || seatsNum < 0)) {
      setErr("El número de plazas debe ser un entero positivo");
      return;
    }
    setErr(null);
    setBusy(true);
    try {
      const created = await createAdminConvocatoria(token, {
        track_id: trackIdNum,
        code: newCode.trim(),
        title: newTitle.trim(),
        year: yearNum,
        turn: newTurn,
        seats: seatsNum,
        boe_id: newBoeId.trim() || null,
        boe_url: newBoeUrl.trim() || null,
        portal_url: newPortalUrl.trim() || null,
        phase: newPhase,
        is_published: newPublished,
      });
      setNewCode("");
      setNewTitle("");
      setNewSeats("");
      setNewBoeId("");
      setNewBoeUrl("");
      setNewPortalUrl("");
      await loadAll();
      setSelectedId(created.id);
    } catch (e) {
      setErr(catchToMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const saveSelected = async () => {
    if (!selected) return;
    const seatsNum = editSeats.trim() === "" ? null : Number(editSeats);
    if (seatsNum !== null && (!Number.isInteger(seatsNum) || seatsNum < 0)) {
      setErr("El número de plazas debe ser un entero positivo");
      return;
    }
    setErr(null);
    setBusy(true);
    setSavedMsg(null);
    try {
      const updated = await updateAdminConvocatoria(token, selected.id, {
        title: editTitle.trim(),
        phase: editPhase,
        turn: editTurn,
        seats: seatsNum,
        boe_id: editBoeId.trim(),
        boe_url: editBoeUrl.trim(),
        portal_url: editPortalUrl.trim(),
        is_published: editPublished,
      });
      setConvocatorias((prev) => prev.map((c) => (c.id === updated.id ? updated : c)));
      setSavedMsg("Convocatoria actualizada");
    } catch (e) {
      setErr(catchToMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const removeSelected = async () => {
    if (!selected) return;
    setErr(null);
    setBusy(true);
    try {
      await deleteAdminConvocatoria(token, selected.id);
      await loadAll();
    } catch (e) {
      setErr(catchToMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const unpublishSelected = async () => {
    if (!selected) return;
    setErr(null);
    setBusy(true);
    try {
      const updated = await updateAdminConvocatoria(token, selected.id, { is_published: false });
      setConvocatorias((prev) => prev.map((c) => (c.id === updated.id ? updated : c)));
    } catch (e) {
      setErr(catchToMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const addMilestone = async () => {
    if (!selected) return;
    if (!msTitle.trim()) {
      setErr("Indica el título del hito");
      return;
    }
    setErr(null);
    setBusy(true);
    try {
      await addAdminMilestone(token, selected.id, {
        kind: msKind,
        title: msTitle.trim(),
        starts_at: msStartsAt || null,
        ends_at: msEndsAt || null,
        is_critical: msCritical,
        official_url: msOfficialUrl.trim() || null,
        notes: msNotes.trim() || null,
        sort_order: selected.milestones.length + 1,
      });
      setMsTitle("");
      setMsStartsAt("");
      setMsEndsAt("");
      setMsOfficialUrl("");
      setMsNotes("");
      await loadAll();
    } catch (e) {
      setErr(catchToMessage(e));
    } finally {
      setBusy(false);
    }
  };

  const removeMilestone = async (milestoneId: number) => {
    if (!selected) return;
    setErr(null);
    setBusy(true);
    try {
      await deleteAdminMilestone(token, selected.id, milestoneId);
      await loadAll();
    } catch (e) {
      setErr(catchToMessage(e));
    } finally {
      setBusy(false);
    }
  };

  return {
    tracks,
    convocatorias,
    selected,
    selectedId,
    setSelectedId,
    loading,
    busy,
    savedMsg,
    newTrackId,
    setNewTrackId,
    newCode,
    setNewCode,
    newTitle,
    setNewTitle,
    newYear,
    setNewYear,
    newTurn,
    setNewTurn,
    newSeats,
    setNewSeats,
    newPhase,
    setNewPhase,
    newBoeId,
    setNewBoeId,
    newBoeUrl,
    setNewBoeUrl,
    newPortalUrl,
    setNewPortalUrl,
    newPublished,
    setNewPublished,
    editTitle,
    setEditTitle,
    editPhase,
    setEditPhase,
    editTurn,
    setEditTurn,
    editSeats,
    setEditSeats,
    editBoeId,
    setEditBoeId,
    editBoeUrl,
    setEditBoeUrl,
    editPortalUrl,
    setEditPortalUrl,
    editPublished,
    setEditPublished,
    msKind,
    setMsKind,
    msTitle,
    setMsTitle,
    msStartsAt,
    setMsStartsAt,
    msEndsAt,
    setMsEndsAt,
    msCritical,
    setMsCritical,
    msOfficialUrl,
    setMsOfficialUrl,
    msNotes,
    setMsNotes,
    loadAll,
    createConvocatoria,
    saveSelected,
    removeSelected,
    unpublishSelected,
    addMilestone,
    removeMilestone,
  };
}
