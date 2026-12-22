import { useState } from "react";
import { catchToMessage } from "../../../shared/api/errors";
import type { AdminTrainerStatsGroup, EntitlementRow, ExamTrack } from "../../../shared/api/types";
import {
  createTrack,
  grantEntitlement,
  loadEntitlements,
  loadExamTracks,
  loadTrainerStats,
  revokeEntitlement,
} from "../data/adminApi";

export function useAdmin(token: string, setErr: (value: string | null) => void) {
  const [adminTracks, setAdminTracks] = useState<ExamTrack[] | null>(null);
  const [adminStats, setAdminStats] = useState<AdminTrainerStatsGroup[] | null>(null);
  const [entitlements, setEntitlements] = useState<EntitlementRow[] | null>(null);
  const [newTrackSlug, setNewTrackSlug] = useState("");
  const [newTrackTitle, setNewTrackTitle] = useState("");
  const [newTrackLevel, setNewTrackLevel] = useState("estatal");
  const [newTrackPublished, setNewTrackPublished] = useState(false);
  const [grantEmail, setGrantEmail] = useState("formador@example.com");
  const [grantTrackId, setGrantTrackId] = useState("");

  const loadTracks = async () => {
    setErr(null);
    try {
      setAdminTracks(await loadExamTracks(token));
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const loadStats = async () => {
    setErr(null);
    try {
      setAdminStats(await loadTrainerStats(token));
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const loadGrants = async () => {
    setErr(null);
    try {
      setEntitlements(await loadEntitlements(token));
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const addTrack = async () => {
    setErr(null);
    try {
      await createTrack(token, {
        slug: newTrackSlug.trim(),
        title: newTrackTitle.trim(),
        administration_level: newTrackLevel,
        is_published: newTrackPublished,
        profile_metadata: null,
      });
      setNewTrackSlug("");
      setNewTrackTitle("");
      await loadTracks();
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const grant = async () => {
    setErr(null);
    const tid = parseInt(grantTrackId, 10);
    if (!grantEmail.trim() || Number.isNaN(tid)) {
      setErr("Email e ID de itinerario válidos");
      return;
    }
    try {
      await grantEntitlement(token, grantEmail.trim(), tid);
      await loadGrants();
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const revoke = async (trainerId: number, trackId: number) => {
    setErr(null);
    try {
      await revokeEntitlement(token, trainerId, trackId);
      await loadGrants();
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  return {
    adminTracks,
    adminStats,
    entitlements,
    newTrackSlug,
    setNewTrackSlug,
    newTrackTitle,
    setNewTrackTitle,
    newTrackLevel,
    setNewTrackLevel,
    newTrackPublished,
    setNewTrackPublished,
    grantEmail,
    setGrantEmail,
    grantTrackId,
    setGrantTrackId,
    loadTracks,
    loadStats,
    loadGrants,
    addTrack,
    grant,
    revoke,
  };
}
