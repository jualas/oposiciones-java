import type { paths } from "./schema";
import { formatApiError } from "./errors";

type ContractPath = keyof paths;

/** Construye una URL solo con paths que existen en contracts/openapi.json. */
export function contractUrl(
  path: ContractPath,
  params: Record<string, string | number> = {},
  query: Record<string, string | number | undefined> = {},
): string {
  let url: string = path;
  for (const [key, value] of Object.entries(params)) {
    url = url.replace(`{${key}}`, encodeURIComponent(String(value)));
  }
  const search = new URLSearchParams();
  for (const [key, value] of Object.entries(query)) {
    if (value !== undefined) search.set(key, String(value));
  }
  const qs = search.toString();
  return qs ? `${url}?${qs}` : url;
}

export async function api<T>(
  path: string,
  opts: RequestInit & { token?: string | null } = {},
): Promise<T> {
  const { token, ...rest } = opts;
  const headers: Record<string, string> = {
    ...(rest.headers as Record<string, string>),
  };
  if (rest.body !== undefined && rest.body !== null) {
    headers["Content-Type"] = "application/json";
  }
  if (token) headers.Authorization = `Bearer ${token}`;
  const r = await fetch(path, { ...rest, headers });
  const text = await r.text();
  if (!r.ok) {
    let data: unknown = null;
    try {
      data = text ? JSON.parse(text) : null;
    } catch {
      data = text;
    }
    throw new Error(formatApiError(data, r.statusText || `HTTP ${r.status}`));
  }
  if (r.status === 204 || !text) {
    return undefined as T;
  }
  return JSON.parse(text) as T;
}
