import { useCallback, useEffect, useState } from "react";
import { catchToMessage } from "../../../shared/api/errors";
import type { ApiTokenCreatedOut, ApiTokenOut } from "../../../shared/api/types";
import { createApiToken, listApiTokens, revokeApiToken } from "../data/authApi";

export function useApiTokens(token: string, setErr: (value: string | null) => void) {
  const [tokens, setTokens] = useState<ApiTokenOut[] | null>(null);
  const [loading, setLoading] = useState(false);
  const [name, setName] = useState("");
  const [expiresInDays, setExpiresInDays] = useState(30);
  const [justCreated, setJustCreated] = useState<ApiTokenCreatedOut | null>(null);
  const [copied, setCopied] = useState(false);

  const load = useCallback(async () => {
    setErr(null);
    setLoading(true);
    try {
      setTokens(await listApiTokens(token));
    } catch (e) {
      setErr(catchToMessage(e));
    } finally {
      setLoading(false);
    }
  }, [token, setErr]);

  useEffect(() => {
    void load();
  }, [load]);

  const create = async () => {
    const clean = name.trim();
    if (!clean) {
      setErr("Indica un nombre descriptivo para el token (p. ej. Claude escritorio)");
      return;
    }
    setErr(null);
    setCopied(false);
    try {
      const created = await createApiToken(token, clean, expiresInDays);
      setJustCreated(created);
      setName("");
      await load();
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const revoke = async (tokenId: number) => {
    setErr(null);
    try {
      await revokeApiToken(token, tokenId);
      if (justCreated?.id === tokenId) setJustCreated(null);
      await load();
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const copyCreated = async () => {
    if (!justCreated) return;
    try {
      await navigator.clipboard.writeText(justCreated.token);
      setCopied(true);
    } catch {
      setCopied(false);
    }
  };

  return {
    tokens,
    loading,
    name,
    setName,
    expiresInDays,
    setExpiresInDays,
    justCreated,
    copied,
    load,
    create,
    revoke,
    copyCreated,
  };
}
