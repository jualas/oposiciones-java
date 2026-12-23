import { useCallback, useEffect, useState } from "react";
import { catchToMessage } from "../../../shared/api/errors";
import type { User, UserRole } from "../../../shared/api/types";
import {
  fetchMe,
  loginRequest,
  logoutRequest,
  refreshSessionRequest,
  registerRequest,
  switchRoleRequest,
} from "../data/authApi";

const TOKEN_KEY = "token";
const REFRESH_KEY = "refresh_token";
const ACTIVE_ROLE_KEY = "active_role";
const SILENT_REFRESH_MS = 45 * 60 * 1000;

function readStoredActiveRole(): UserRole | null {
  const raw = sessionStorage.getItem(ACTIVE_ROLE_KEY);
  if (raw === "administrador" || raw === "formador" || raw === "opositor") {
    return raw;
  }
  return null;
}

export function useSession(setErr: (value: string | null) => void) {
  const [token, setToken] = useState<string | null>(() => localStorage.getItem(TOKEN_KEY));
  const [me, setMe] = useState<User | null>(null);
  const [switchingRole, setSwitchingRole] = useState(false);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [registerConvocatoria, setRegisterConvocatoria] = useState("");

  const clearSession = useCallback(() => {
    setMe(null);
    setToken(null);
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(REFRESH_KEY);
    sessionStorage.removeItem(ACTIVE_ROLE_KEY);
  }, []);

  const refreshMe = useCallback(async () => {
    if (!token) {
      setMe(null);
      return;
    }
    try {
      const u = await fetchMe(token);
      setMe(u);
      sessionStorage.setItem(ACTIVE_ROLE_KEY, u.role);
    } catch {
      const storedRefresh = localStorage.getItem(REFRESH_KEY);
      if (!storedRefresh) {
        clearSession();
        return;
      }
      try {
        const rotated = await refreshSessionRequest(storedRefresh, readStoredActiveRole());
        localStorage.setItem(TOKEN_KEY, rotated.access_token);
        if (rotated.refresh_token) {
          localStorage.setItem(REFRESH_KEY, rotated.refresh_token);
        }
        setToken(rotated.access_token);
        const u = await fetchMe(rotated.access_token);
        setMe(u);
        sessionStorage.setItem(ACTIVE_ROLE_KEY, u.role);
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
        const rotated = await refreshSessionRequest(storedRefresh, readStoredActiveRole());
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
      sessionStorage.removeItem(ACTIVE_ROLE_KEY);
      if (t.refresh_token) {
        localStorage.setItem(REFRESH_KEY, t.refresh_token);
      }
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const switchRole = async (targetRole: UserRole) => {
    if (!token || !me || targetRole === me.role) return;
    setErr(null);
    setSwitchingRole(true);
    try {
      const res = await switchRoleRequest(token, targetRole);
      localStorage.setItem(TOKEN_KEY, res.access_token);
      sessionStorage.setItem(ACTIVE_ROLE_KEY, targetRole);
      setToken(res.access_token);
      const u = await fetchMe(res.access_token);
      setMe(u);
    } catch (e) {
      setErr(catchToMessage(e));
    } finally {
      setSwitchingRole(false);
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
    switchingRole,
    email,
    setEmail,
    password,
    setPassword,
    registerConvocatoria,
    setRegisterConvocatoria,
    refreshMe,
    switchRole,
    login,
    register,
    logout,
  };
}


