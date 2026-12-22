import { useCallback, useEffect, useState } from "react";
import { catchToMessage } from "../../../shared/api/errors";
import type { User } from "../../../shared/api/types";
import { fetchMe, loginRequest, registerRequest } from "../data/authApi";

export function useSession(setErr: (value: string | null) => void) {
  const [token, setToken] = useState<string | null>(() => localStorage.getItem("token"));
  const [me, setMe] = useState<User | null>(null);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [registerConvocatoria, setRegisterConvocatoria] = useState("");

  const refreshMe = useCallback(async () => {
    if (!token) {
      setMe(null);
      return;
    }
    try {
      const u = await fetchMe(token);
      setMe(u);
    } catch {
      setMe(null);
      setToken(null);
      localStorage.removeItem("token");
    }
  }, [token]);

  useEffect(() => {
    void refreshMe();
  }, [refreshMe]);

  const login = async () => {
    setErr(null);
    try {
      const t = await loginRequest(email, password);
      setToken(t.access_token);
      localStorage.setItem("token", t.access_token);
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
    setToken(null);
    localStorage.removeItem("token");
    setMe(null);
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
