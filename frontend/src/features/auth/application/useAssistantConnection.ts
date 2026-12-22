import { useCallback, useEffect, useState } from "react";
import { catchToMessage } from "../../../shared/api/errors";
import type { McpConnectionConfig } from "../../../shared/api/types";
import { fetchMcpConfig } from "../data/authApi";
import { useApiTokens } from "./useApiTokens";

export function useAssistantConnection(token: string, setErr: (value: string | null) => void) {
  const tokens = useApiTokens(token, setErr);
  const [config, setConfig] = useState<McpConnectionConfig | null>(null);
  const [copied, setCopied] = useState<string | null>(null);

  const loadConfig = useCallback(async () => {
    try {
      setConfig(await fetchMcpConfig(token));
    } catch (e) {
      setErr(catchToMessage(e));
    }
  }, [token, setErr]);

  useEffect(() => {
    void loadConfig();
  }, [loadConfig]);

  const copy = async (label: string, value: string) => {
    try {
      await navigator.clipboard.writeText(value);
      setCopied(label);
    } catch {
      setCopied(null);
      setErr("No se pudo copiar. Selecciona el texto y cópialo a mano.");
    }
  };

  return { ...tokens, config, copied, copy, loadConfig };
}
