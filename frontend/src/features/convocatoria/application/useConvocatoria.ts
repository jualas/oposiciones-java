import { useCallback, useEffect, useState } from "react";
import { catchToMessage } from "../../../shared/api/errors";
import type { ConvocatoriaEvent, User } from "../../../shared/api/types";
import { loadConvocatoriaHistory, saveConvocatoria } from "../data/convocatoriaApi";

export function useConvocatoria(
  token: string,
  me: User,
  setErr: (value: string | null) => void,
  refreshMe: () => Promise<void>,
) {
  const [convocatoriaInput, setConvocatoriaInput] = useState(me.convocatoria_id ?? "");
  const [convocatoriaHistory, setConvocatoriaHistory] = useState<ConvocatoriaEvent[] | null>(null);

  useEffect(() => {
    setConvocatoriaInput(me.convocatoria_id ?? "");
  }, [me.convocatoria_id]);

  const loadHistory = useCallback(async () => {
    setErr(null);
    try {
      const rows = await loadConvocatoriaHistory(token);
      setConvocatoriaHistory(rows);
    } catch (e) {
      setErr(catchToMessage(e));
    }
  }, [token, setErr]);

  useEffect(() => {
    void loadHistory();
  }, [loadHistory]);

  const saveMyConvocatoria = async () => {
    setErr(null);
    try {
      const t = convocatoriaInput.trim();
      await saveConvocatoria(token, t || null);
      await refreshMe();
      await loadHistory();
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  return {
    convocatoriaInput,
    setConvocatoriaInput,
    convocatoriaHistory,
    saveMyConvocatoria,
    loadHistory,
  };
}

