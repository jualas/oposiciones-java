import { useMemo, useState } from "react";
import { catchToMessage } from "../../../shared/api/errors";
import type { AdminTrainerStatsGroup, CuerpoCatalog, EntitlementRow, ExamTrack } from "../../../shared/api/types";
import {
  createTrack,
  grantEntitlement,
  loadCuerpos,
  loadEntitlements,
  loadExamTracks,
  loadTrainerStats,
  prepararCuerpo,
  revokeEntitlement,
} from "../data/adminApi";
import { filterCuerpos, uniqueSorted } from "../domain/catalogFilter";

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
  const [catalog, setCatalog] = useState<CuerpoCatalog | null>(null);
  const [catalogQuery, setCatalogQuery] = useState("");
  const [catalogFamilia, setCatalogFamilia] = useState("");
  const [catalogNivel, setCatalogNivel] = useState("");
  const [catalogGrupo, setCatalogGrupo] = useState("");
  const [catalogSelectedId, setCatalogSelectedId] = useState<string | null>(null);
  const [catalogBusyId, setCatalogBusyId] = useState<string | null>(null);

  const filteredCuerpos = useMemo(
    () => (catalog ? filterCuerpos(catalog.cuerpos, catalogQuery, catalogFamilia, catalogNivel, catalogGrupo) : []),
    [catalog, catalogQuery, catalogFamilia, catalogNivel, catalogGrupo],
  );
  const selectedCuerpo =
    filteredCuerpos.find((cuerpo) => cuerpo.id === catalogSelectedId) ?? filteredCuerpos[0] ?? null;
  const catalogFamilias = useMemo(() => (catalog ? uniqueSorted(catalog.cuerpos.map((cuerpo) => cuerpo.familia)) : []), [catalog]);
  const catalogNiveles = useMemo(() => (catalog ? uniqueSorted(catalog.cuerpos.map((cuerpo) => cuerpo.nivel)) : []), [catalog]);
  const catalogGrupos = useMemo(() => (catalog ? uniqueSorted(catalog.cuerpos.map((cuerpo) => cuerpo.grupo)) : []), [catalog]);

  const loadCatalog = async () => {
    setErr(null);
    try {
      const data = await loadCuerpos(token);
      setCatalog(data);
      if (!catalogSelectedId && data.cuerpos.length > 0) {
        setCatalogSelectedId(data.cuerpos[0].id);
      }
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const addCuerpo = async (cuerpoId: string) => {
    setErr(null);
    setCatalogBusyId(cuerpoId);
    try {
      await prepararCuerpo(token, cuerpoId);
      await loadCatalog();
      await loadTracks();
    } catch (e) {
      setErr(catchToMessage(e));
    } finally {
      setCatalogBusyId(null);
    }
  };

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
    catalog,
    catalogQuery,
    setCatalogQuery,
    catalogFamilia,
    setCatalogFamilia,
    catalogNivel,
    setCatalogNivel,
    catalogGrupo,
    setCatalogGrupo,
    catalogSelectedId,
    setCatalogSelectedId,
    catalogBusyId,
    filteredCuerpos,
    selectedCuerpo,
    catalogFamilias,
    catalogNiveles,
    catalogGrupos,
    loadCatalog,
    addCuerpo,
    loadTracks,
    loadStats,
    loadGrants,
    addTrack,
    grant,
    revoke,
  };
}
