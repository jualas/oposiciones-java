/** Evita `String(obj)` → "[object Object]" cuando la API anida objetos en `msg` / `detail`. */
export function stringifyUnknown(v: unknown): string {
  if (v === null || v === undefined) return "";
  if (typeof v === "string") return v;
  if (typeof v === "number" || typeof v === "boolean") return String(v);
  if (v instanceof Error) return v.message;
  try {
    return JSON.stringify(v);
  } catch {
    return "Error desconocido";
  }
}

function validationItemMessage(item: unknown): string {
  if (typeof item === "string") return item;
  if (item && typeof item === "object" && "msg" in item) {
    return stringifyUnknown((item as { msg: unknown }).msg);
  }
  return stringifyUnknown(item);
}

/** FastAPI: `detail` string | lista de validación | objeto; a veces `msg` no es string. */
export function formatApiError(data: unknown, fallback: string): string {
  if (typeof data === "string") return data;
  if (!data || typeof data !== "object") return fallback;
  const o = data as Record<string, unknown>;
  if ("detail" in o) {
    const d = o.detail;
    if (typeof d === "string") return d;
    if (Array.isArray(d)) {
      const parts = d.map(validationItemMessage).filter(Boolean);
      return parts.length > 0 ? parts.join("; ") : fallback;
    }
    if (d && typeof d === "object" && "msg" in d) {
      return stringifyUnknown((d as { msg: unknown }).msg);
    }
    if (d !== null && d !== undefined) return stringifyUnknown(d);
  }
  if (typeof o.message === "string") return o.message;
  return fallback;
}

export function catchToMessage(e: unknown): string {
  if (e instanceof Error) return e.message;
  return stringifyUnknown(e);
}
