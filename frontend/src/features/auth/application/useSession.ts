import { useCallback, useEffect, useState } from "react";
import { catchToMessage } from "../../../shared/api/errors";
import type { User } from "../../../shared/api/types";
import {
  fetchMe,
  loginRequest,
  logoutRequest,
  refreshSessionRequest,
  registerRequest,
} from "../data/authApi";

const TOKEN_KEY = "token";
const REFRESH_KEY = "refresh_token";
const SILENT_REFRESH_MS = 45 * 60 * 1000;

export function useSession(setErr: (value: string | null) => void) {
  const [token, setToken] = useState<string | null>(() => localStorage.getItem(TOKEN_KEY));
  const [me, setMe] = useState<User | null>(null);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [registerConvocatoria, setRegisterConvocatoria] = useState("");

  const clearSession = useCallback(() => {
    setMe(null);
    setToken(null);
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(REFRESH_KEY);
  }, []);

  const refreshMe = useCallback(async () => {
    if (!token) {
      setMe(null);
      return;
    }
    try {
      const u = await fetchMe(token);
      setMe(u);
    } catch {
      const storedRefresh = localStorage.getItem(REFRESH_KEY);
      if (!storedRefresh) {
        clearSession();
        return;
      }
      try {
        const rotated = await refreshSessionRequest(storedRefresh);
        localStorage.setItem(TOKEN_KEY, rotated.access_token);
        if (rotated.refresh_token) {
          localStorage.setItem(REFRESH_KEY, rotated.refresh_token);
        }
        setToken(rotated.access_token);
        const u = await fetchMe(rotated.access_token);
        setMe(u);
      } catch {
        clearSession();
      }
    }
  }, [token, clearSession]);

  useEffect(() => {
    void refreshMe();
  }, [refreshMe]);

  useEffect(() => {
    if (!token) return;
    const timer = window.setInterval(async () => {
      const storedRefresh = localStorage.getItem(REFRESH_KEY);
      if (!storedRefresh) return;
      try {
        const rotated = await refreshSessionRequest(storedRefresh);
        localStorage.setItem(TOKEN_KEY, rotated.access_token);
        if (rotated.refresh_token) {
          localStorage.setItem(REFRESH_KEY, rotated.refresh_token);
        }
        setToken(rotated.access_token);
      } catch {
        clearSession();
      }
    }, SILENT_REFRESH_MS);
    return () => window.clearInterval(timer);
  }, [token, clearSession]);

  const login = async () => {
    setErr(null);
    try {
      const t = await loginRequest(email, password);
      setToken(t.access_token);
      localStorage.setItem(TOKEN_KEY, t.access_token);
      if (t.refresh_token) {
        localStorage.setItem(REFRESH_KEY, t.refresh_token);
      }
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const register = async () => {
    setErr(null);
    try {
      const regBody: {
        email: string;
        password: string;
        role: "opositor";
        convocatoria_id?: string;
      } = { email, password, role: "opositor" };
      const c = registerConvocatoria.trim();
      if (c) regBody.convocatoria_id = c;
      await registerRequest(regBody);
      await login();
      setRegisterConvocatoria("");
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const logout = () => {
    const storedRefresh = localStorage.getItem(REFRESH_KEY);
    clearSession();
    if (storedRefresh) {
      void logoutRequest(storedRefresh).catch(() => undefined);
    }
  };

  return {
    token,
    me,
    email,
    setEmail,
    password,
    setPassword,
    registerConvocatoria,
    setRegisterConvocatoria,
    refreshMe,
    login,
    register,
    logout,
  };
}

