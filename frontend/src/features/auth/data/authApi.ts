import { api, contractUrl } from "../../../shared/api/client";
import type { Token, User, UserRole } from "../../../shared/api/types";

export function loginRequest(email: string, password: string): Promise<Token> {
  return api<Token>(contractUrl("/api/auth/login"), {
    method: "POST",
    body: JSON.stringify({ email, password }),
  });
}

export function refreshSessionRequest(
  refreshToken: string,
  activeRole?: UserRole | null,
): Promise<Token> {
  const payload: { refresh_token: string; active_role?: UserRole } = {
    refresh_token: refreshToken,
  };
  if (activeRole) payload.active_role = activeRole;
  return api<Token>(contractUrl("/api/auth/refresh"), {
    method: "POST",
    body: JSON.stringify(payload),
  });
}

export function switchRoleRequest(token: string, role: UserRole): Promise<Token> {
  return api<Token>(contractUrl("/api/auth/switch-role"), {
    method: "POST",
    token,
    body: JSON.stringify({ role }),
  });
}

export function logoutRequest(refreshToken: string): Promise<void> {
  return api<void>(contractUrl("/api/auth/logout"), {
    method: "POST",
    body: JSON.stringify({ refresh_token: refreshToken }),
  });
}

export function registerRequest(body: {
  email: string;
  password: string;
  role: "opositor";
  convocatoria_id?: string;
}): Promise<unknown> {
  return api(contractUrl("/api/auth/register"), {
    method: "POST",
    body: JSON.stringify(body),
  });
}

export function fetchMe(token: string): Promise<User> {
  return api<User>(contractUrl("/api/auth/me"), { token });
}


