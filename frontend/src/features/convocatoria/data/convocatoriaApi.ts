import { api, contractUrl } from "../../../shared/api/client";
import type { ConvocatoriaEvent, User } from "../../../shared/api/types";

export function saveConvocatoria(token: string, convocatoriaId: string | null): Promise<User> {
  return api<User>(contractUrl("/api/auth/me/convocatoria"), {
    method: "PATCH",
    token,
    body: JSON.stringify({ convocatoria_id: convocatoriaId }),
  });
}

export function loadConvocatoriaHistory(token: string): Promise<ConvocatoriaEvent[]> {
  return api<ConvocatoriaEvent[]>(contractUrl("/api/auth/me/convocatoria-history"), { token });
}
