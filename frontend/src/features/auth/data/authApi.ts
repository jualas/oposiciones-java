import { api, contractUrl } from "../../../shared/api/client";
import type { Token, User } from "../../../shared/api/types";

export function loginRequest(email: string, password: string): Promise<Token> {
  return api<Token>(contractUrl("/api/auth/login"), {
    method: "POST",
    body: JSON.stringify({ email, password }),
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
