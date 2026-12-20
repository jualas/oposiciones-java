import { useCallback, useEffect, useMemo, useState } from "react";

/** Filtro de convocatoria en panel formador (valores sentinel). */
const TRAINER_FILTER_ALL = "__all__";
const TRAINER_FILTER_NONE = "__none__";

function collectConvocatoriaIdsFromTrainerDash(dash: TrainerGroup[]): string[] {
  const s = new Set<string>();
  for (const g of dash) {
    for (const m of g.members) {
      if (m.convocatoria_id) s.add(m.convocatoria_id);
    }
  }
  return Array.from(s).sort();
}

function memberMatchesTrainerConvocatoriaFilter(
  convocatoriaId: string | null | undefined,
  filter: string,
): boolean {
  if (filter === TRAINER_FILTER_ALL) return true;
  if (filter === TRAINER_FILTER_NONE) return !convocatoriaId;
  return convocatoriaId === filter;
}

function filterTrainerGroupsByConvocatoria(
  groups: TrainerGroup[],
  filter: string,
): TrainerGroup[] {
  if (filter === TRAINER_FILTER_ALL) return groups;
  return groups
    .map((g) => ({
      ...g,
      members: g.members.filter((m) =>
        memberMatchesTrainerConvocatoriaFilter(m.convocatoria_id, filter),
      ),
    }))
    .filter((g) => g.members.length > 0);
}

type User = {
  id: number;
  email: string;
  role: string;
  full_name: string | null;
  convocatoria_id?: string | null;
  convocatoria_set_at?: string | null;
};
type Question = { id: number; text: string; options: string[]; article_ref: string | null };
type TrainerGroup = {
  group_id: number;
  group_name: string;
  members: {
    user_id: number;
    email: string;
    attempts_total: number;
    accuracy: number;
    convocatoria_id?: string | null;
  }[];
  weak_articles: (string | number)[][];
};

type ExamTrack = {
  id: number;
  slug: string;
  title: string;
  administration_level: string;
  is_published: boolean;
  profile_metadata: Record<string, unknown> | null;
  created_at: string;
};

type AdminTrainerStatsGroup = TrainerGroup & { owner_id: number; owner_email: string };

type EntitlementRow = {
  id: number;
  trainer_id: number;
  trainer_email: string;
  track_id: number;
  track_slug: string;
  track_title: string;
  granted_at: string;
};

type MemberGroup = { group_id: number; name: string; track_id: number | null };

type ConvocatoriaEvent = {
  id: number;
  user_id: number;
  previous_convocatoria_id: string | null;
  new_convocatoria_id: string | null;
  source: string;
  recorded_at: string;
};

type GroupOwned = {
  id: number;
  name: string;
  description: string | null;
  syllabus_label: string;
  track_id: number | null;
  owner_id: number;
  created_at: string;
};

type SyllabusOut = {
  id: number;
  group_id: number;
  title: string;
  track_id: number | null;
  created_at: string;
};

type SyllabusItemOut = {
  id: number;
  syllabus_id: number;
  title: string;
  body: string | null;
  sort_order: number;
};

type SyllabusVisibleBlock = {
  syllabus_id: number;
  syllabus_title: string;
  items: { id: number; title: string; body: string | null; opens_at: string }[];
};

/** Evita `String(obj)` → "[object Object]" cuando la API anida objetos en `msg` / `detail`. */
function stringifyUnknown(v: unknown): string {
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
function formatApiError(data: unknown, fallback: string): string {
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

function catchToMessage(e: unknown): string {
  if (e instanceof Error) return e.message;
  return stringifyUnknown(e);
}

async function api<T>(
  path: string,
  opts: RequestInit & { token?: string | null } = {}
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

export default function App() {
  const [token, setToken] = useState<string | null>(() => localStorage.getItem("token"));
  const [me, setMe] = useState<User | null>(null);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [err, setErr] = useState<string | null>(null);
  const [questions, setQuestions] = useState<Question[]>([]);
  const [pick, setPick] = useState<Record<number, number>>({});
  const [result, setResult] = useState<string | null>(null);
  const [dash, setDash] = useState<TrainerGroup[] | null>(null);

  const [adminTracks, setAdminTracks] = useState<ExamTrack[] | null>(null);
  const [adminStats, setAdminStats] = useState<AdminTrainerStatsGroup[] | null>(null);
  const [entitlements, setEntitlements] = useState<EntitlementRow[] | null>(null);
  const [newTrackSlug, setNewTrackSlug] = useState("");
  const [newTrackTitle, setNewTrackTitle] = useState("");
  const [newTrackLevel, setNewTrackLevel] = useState("estatal");
  const [newTrackPublished, setNewTrackPublished] = useState(false);
  const [grantEmail, setGrantEmail] = useState("formador@example.com");
  const [grantTrackId, setGrantTrackId] = useState("");

  const [trainerGroups, setTrainerGroups] = useState<GroupOwned[] | null>(null);
  const [newGroupName, setNewGroupName] = useState("");
  const [syllabusGroupId, setSyllabusGroupId] = useState("");
  const [syllabi, setSyllabi] = useState<SyllabusOut[] | null>(null);
  const [newSyllabusTitle, setNewSyllabusTitle] = useState("");
  const [activeSyllabusId, setActiveSyllabusId] = useState("");
  const [newItemTitle, setNewItemTitle] = useState("");
  const [newItemBody, setNewItemBody] = useState("");
  const [items, setItems] = useState<SyllabusItemOut[] | null>(null);
  const [scheduleItemId, setScheduleItemId] = useState("");
  const [scheduleOpensLocal, setScheduleOpensLocal] = useState("");

  const [memberGroups, setMemberGroups] = useState<MemberGroup[] | null>(null);
  const [studentGroupId, setStudentGroupId] = useState("");
  const [visibleSyllabus, setVisibleSyllabus] = useState<SyllabusVisibleBlock[] | null>(null);
  const [registerConvocatoria, setRegisterConvocatoria] = useState("");
  const [convocatoriaInput, setConvocatoriaInput] = useState("");
  const [convocatoriaHistory, setConvocatoriaHistory] = useState<ConvocatoriaEvent[] | null>(null);
  const [trainerConvocatoriaFilter, setTrainerConvocatoriaFilter] = useState(TRAINER_FILTER_ALL);
  const roleLabel: Record<string, string> = {
    opositor: "Opositor",
    formador: "Formador",
    administrador: "Administrador",
  };

  const refreshMe = useCallback(async () => {
    if (!token) {
      setMe(null);
      return;
    }
    try {
      const u = await api<User>("/api/auth/me", { token });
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

  useEffect(() => {
    if (me?.role === "opositor") {
      setConvocatoriaInput(me.convocatoria_id ?? "");
    }
  }, [me?.convocatoria_id, me?.role]);

  const trainerConvocatoriaOptions = useMemo(
    () => (dash ? collectConvocatoriaIdsFromTrainerDash(dash) : []),
    [dash],
  );

  const filteredTrainerDash = useMemo(
    () => (dash ? filterTrainerGroupsByConvocatoria(dash, trainerConvocatoriaFilter) : null),
    [dash, trainerConvocatoriaFilter],
  );

  useEffect(() => {
    if (!dash || trainerConvocatoriaFilter === TRAINER_FILTER_ALL) return;
    if (trainerConvocatoriaFilter === TRAINER_FILTER_NONE) return;
    if (!trainerConvocatoriaOptions.includes(trainerConvocatoriaFilter)) {
      setTrainerConvocatoriaFilter(TRAINER_FILTER_ALL);
    }
  }, [dash, trainerConvocatoriaFilter, trainerConvocatoriaOptions]);

  const login = async () => {
    setErr(null);
    try {
      const t = await api<{ access_token: string }>("/api/auth/login", {
        method: "POST",
        body: JSON.stringify({ email, password }),
      });
      setToken(t.access_token);
      localStorage.setItem("token", t.access_token);
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const register = async () => {
    setErr(null);
    try {
      const regBody: Record<string, unknown> = {
        email,
        password,
        role: "opositor",
      };
      const c = registerConvocatoria.trim();
      if (c) regBody.convocatoria_id = c;
      await api("/api/auth/register", {
        method: "POST",
        body: JSON.stringify(regBody),
      });
      await login();
      setRegisterConvocatoria("");
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const saveMyConvocatoria = async () => {
    setErr(null);
    try {
      const body: Record<string, unknown> = {};
      const t = convocatoriaInput.trim();
      body.convocatoria_id = t || null;
      await api<User>("/api/auth/me/convocatoria", {
        method: "PATCH",
        token,
        body: JSON.stringify(body),
      });
      await refreshMe();
      setConvocatoriaHistory(null);
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const loadConvocatoriaHistory = async () => {
    setErr(null);
    try {
      const rows = await api<ConvocatoriaEvent[]>("/api/auth/me/convocatoria-history", {
        token,
      });
      setConvocatoriaHistory(rows);
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const loadPractice = async () => {
    setErr(null);
    setResult(null);
    try {
      const q = await api<Question[]>("/api/questions/practice?limit=3", { token });
      setQuestions(q);
      setPick({});
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const submitOne = async (q: Question) => {
    setErr(null);
    const sel = pick[q.id];
    if (sel === undefined) {
      setErr("Selecciona una opción");
      return;
    }
    try {
      const a = await api<{ is_correct: boolean }>("/api/attempts", {
        method: "POST",
        token,
        body: JSON.stringify({ question_id: q.id, selected_index: sel }),
      });
      setResult(a.is_correct ? "Correcto" : "Incorrecto");
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const loadDashboard = async () => {
    setErr(null);
    try {
      const d = await api<TrainerGroup[]>("/api/dashboard/trainer-summary", { token });
      setDash(d);
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const loadAdminTracks = async () => {
    setErr(null);
    try {
      const t = await api<ExamTrack[]>("/api/exam-tracks", { token });
      setAdminTracks(t);
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const loadAdminStats = async () => {
    setErr(null);
    try {
      const s = await api<AdminTrainerStatsGroup[]>("/api/admin/trainer-stats", { token });
      setAdminStats(s);
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const loadEntitlements = async () => {
    setErr(null);
    try {
      const e = await api<EntitlementRow[]>("/api/admin/entitlements", { token });
      setEntitlements(e);
    } catch (ex) {
      setErr(catchToMessage(ex));
    }
  };

  const createTrack = async () => {
    setErr(null);
    try {
      await api("/api/admin/exam-tracks", {
        method: "POST",
        token,
        body: JSON.stringify({
          slug: newTrackSlug.trim(),
          title: newTrackTitle.trim(),
          administration_level: newTrackLevel,
          is_published: newTrackPublished,
          profile_metadata: null,
        }),
      });
      setNewTrackSlug("");
      setNewTrackTitle("");
      await loadAdminTracks();
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const grantEntitlement = async () => {
    setErr(null);
    const tid = parseInt(grantTrackId, 10);
    if (!grantEmail.trim() || Number.isNaN(tid)) {
      setErr("Email e ID de itinerario válidos");
      return;
    }
    try {
      await api("/api/admin/entitlements", {
        method: "POST",
        token,
        body: JSON.stringify({ trainer_email: grantEmail.trim(), track_id: tid }),
      });
      await loadEntitlements();
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const revokeEntitlement = async (trainerId: number, trackId: number) => {
    setErr(null);
    try {
      await api<void>(
        `/api/admin/entitlements?trainer_id=${trainerId}&track_id=${trackId}`,
        { method: "DELETE", token }
      );
      await loadEntitlements();
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const loadTrainerGroups = async () => {
    setErr(null);
    try {
      const g = await api<GroupOwned[]>("/api/groups", { token });
      setTrainerGroups(g);
      if (g.length > 0 && !syllabusGroupId) {
        setSyllabusGroupId(String(g[0].id));
      }
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const createTrainerGroup = async () => {
    setErr(null);
    if (!newGroupName.trim()) return;
    try {
      await api("/api/groups", {
        method: "POST",
        token,
        body: JSON.stringify({ name: newGroupName.trim(), track_id: null }),
      });
      setNewGroupName("");
      await loadTrainerGroups();
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const loadSyllabi = async () => {
    setErr(null);
    const gid = syllabusGroupId.trim();
    if (!gid) return;
    try {
      const s = await api<SyllabusOut[]>(`/api/groups/${gid}/syllabi`, { token });
      setSyllabi(s);
      if (s.length > 0 && !activeSyllabusId) {
        setActiveSyllabusId(String(s[0].id));
      }
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const createSyllabus = async () => {
    setErr(null);
    const gid = syllabusGroupId.trim();
    if (!gid || !newSyllabusTitle.trim()) return;
    try {
      await api(`/api/groups/${gid}/syllabi`, {
        method: "POST",
        token,
        body: JSON.stringify({ title: newSyllabusTitle.trim(), track_id: null }),
      });
      setNewSyllabusTitle("");
      await loadSyllabi();
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const loadItems = async () => {
    setErr(null);
    const sid = activeSyllabusId.trim();
    if (!sid) return;
    try {
      const it = await api<SyllabusItemOut[]>(`/api/syllabi/${sid}/items`, { token });
      setItems(it);
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const createItem = async () => {
    setErr(null);
    const sid = activeSyllabusId.trim();
    if (!sid || !newItemTitle.trim()) return;
    try {
      await api(`/api/syllabi/${sid}/items`, {
        method: "POST",
        token,
        body: JSON.stringify({
          title: newItemTitle.trim(),
          body: newItemBody.trim() || null,
          sort_order: 0,
        }),
      });
      setNewItemTitle("");
      setNewItemBody("");
      await loadItems();
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const saveSchedule = async () => {
    setErr(null);
    const iid = scheduleItemId.trim();
    if (!iid || !scheduleOpensLocal) {
      setErr("Ítem y fecha de apertura");
      return;
    }
    const opensAt = new Date(scheduleOpensLocal).toISOString();
    try {
      await api(`/api/syllabus-items/${iid}/schedule`, {
        method: "POST",
        token,
        body: JSON.stringify({ opens_at: opensAt }),
      });
      setErr(null);
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const loadMemberGroups = async () => {
    setErr(null);
    try {
      const g = await api<MemberGroup[]>("/api/me/member-groups", { token });
      setMemberGroups(g);
      if (g.length > 0 && !studentGroupId) {
        setStudentGroupId(String(g[0].group_id));
      }
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const loadVisibleSyllabus = async () => {
    setErr(null);
    const gid = studentGroupId.trim();
    if (!gid) return;
    try {
      const v = await api<SyllabusVisibleBlock[]>(
        `/api/groups/${gid}/syllabus-visible`,
        { token }
      );
      setVisibleSyllabus(v);
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const logout = () => {
    setToken(null);
    localStorage.removeItem("token");
    setMe(null);
    setDash(null);
    setQuestions([]);
    setAdminTracks(null);
    setAdminStats(null);
    setEntitlements(null);
    setTrainerGroups(null);
    setSyllabi(null);
    setItems(null);
    setMemberGroups(null);
    setVisibleSyllabus(null);
    setConvocatoriaHistory(null);
    setTrainerConvocatoriaFilter(TRAINER_FILTER_ALL);
  };

  return (
    <main className="app-shell">
      <h1 className="app-title">Oposiciones (MVP)</h1>
      {!me ? (
        <div className="card auth-card">
          <h2>Sesión</h2>
          <label>
            Email
            <input value={email} onChange={(e) => setEmail(e.target.value)} />
          </label>
          <label>
            Contraseña
            <input
              type="password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />
          </label>
          <label>
            Convocatoria (opcional, p. ej. TAI-IL_2025)
            <input
              value={registerConvocatoria}
              onChange={(e) => setRegisterConvocatoria(e.target.value)}
              placeholder="ID alineado al manifiesto del proyecto"
            />
          </label>
          {err && <p className="error">{err}</p>}
          <div className="actions">
            <button type="button" className="btn-primary" onClick={() => void login()}>
              Entrar
            </button>
            <button type="button" className="btn-secondary" onClick={() => void register()}>
              Registrar opositor
            </button>
          </div>
          <p className="muted">
            Entorno de pruebas activo. Usa las credenciales de desarrollo del equipo.
          </p>
        </div>
      ) : (
        <>
          <div className="card topbar">
            <div>
              <p>
                <strong>{me.email}</strong>
                <span className="badge badge-role">{roleLabel[me.role] ?? me.role}</span>
              </p>
              {me.role === "opositor" && (
                <p className="muted topbar-sub">
                  {me.convocatoria_id ? (
                    <>
                      Tu convocatoria: <span className="mono">{me.convocatoria_id}</span>
                    </>
                  ) : (
                    <>
                      Sin convocatoria declarada. Indícala en «Mi convocatoria» para informes e IA.
                    </>
                  )}
                </p>
              )}
              {me.role === "formador" && (
                <p className="muted topbar-sub">
                  Tus alumnos declaran convocatoria en su perfil; filtra por convocatoria en el
                  resumen de grupos.
                </p>
              )}
            </div>
            <button type="button" className="btn-ghost" onClick={logout}>
              Salir
            </button>
          </div>

          <div className="dashboard-grid">
            <div className="card">
              <h2>Práctica (Constitución)</h2>
              <p className="muted">Resuelve preguntas y valida tu progreso por intento.</p>
              <button type="button" className="btn-primary" onClick={() => void loadPractice()}>
                Cargar 3 preguntas
              </button>
              {questions.length === 0 && (
                <p className="empty-state">Aún no hay preguntas cargadas en esta sesión.</p>
              )}
              {questions.map((q) => (
                <div key={q.id} className="stack-md">
                  <p>{q.text}</p>
                  {q.options.map((o, i) => (
                    <label key={i} className="option-row">
                      <input
                        type="radio"
                        name={`q-${q.id}`}
                        checked={pick[q.id] === i}
                        onChange={() => setPick({ ...pick, [q.id]: i })}
                      />
                      {o}
                    </label>
                  ))}
                  <button type="button" onClick={() => void submitOne(q)}>
                    Enviar respuesta
                  </button>
                </div>
              ))}
              {result && <p className="result-box">{result}</p>}
            </div>

            {me.role === "opositor" && (
              <div className="card">
                <h2>Mi convocatoria</h2>
                <p className="muted">
                  Identificador estable para segmentar prácticas, informes e IA (mismo criterio que{" "}
                  <span className="mono">scripts/data/tai_convocatorias.yml</span>).
                </p>
                <label>
                  Convocatoria actual
                  <input
                    value={convocatoriaInput}
                    onChange={(e) => setConvocatoriaInput(e.target.value)}
                    placeholder="p. ej. TAI-IL_2025"
                    className="mono"
                  />
                </label>
                <p className="actions">
                  <button type="button" className="btn-primary" onClick={() => void saveMyConvocatoria()}>
                    Guardar
                  </button>
                  <button type="button" className="btn-secondary" onClick={() => void loadConvocatoriaHistory()}>
                    Ver historial de cambios
                  </button>
                </p>
                {me.convocatoria_set_at && (
                  <p className="muted">
                    Última actualización: {new Date(me.convocatoria_set_at).toLocaleString()}
                  </p>
                )}
                {convocatoriaHistory && convocatoriaHistory.length > 0 && (
                  <ul className="stack-md">
                    {convocatoriaHistory.map((ev) => (
                      <li key={ev.id} className="muted">
                        {new Date(ev.recorded_at).toLocaleString()} — [{ev.source}]{" "}
                        <span className="mono">
                          {ev.previous_convocatoria_id ?? "—"} → {ev.new_convocatoria_id ?? "—"}
                        </span>
                      </li>
                    ))}
                  </ul>
                )}
                {convocatoriaHistory && convocatoriaHistory.length === 0 && (
                  <p className="empty-state">Sin cambios registrados aún.</p>
                )}
              </div>
            )}

            {me.role === "opositor" && (
              <div className="card">
                <h2>Temario visible (por calendario)</h2>
                <p className="muted">Solo se muestra el contenido ya abierto para tu grupo.</p>
                <button type="button" onClick={() => void loadMemberGroups()}>
                  Cargar mis grupos
                </button>
                {memberGroups && memberGroups.length > 0 && (
                  <p>
                    <label>
                      Grupo
                      <select
                        value={studentGroupId}
                        onChange={(e) => setStudentGroupId(e.target.value)}
                      >
                        {memberGroups.map((g) => (
                          <option key={g.group_id} value={g.group_id}>
                            {g.name}
                          </option>
                        ))}
                      </select>
                    </label>
                  </p>
                )}
                <button type="button" onClick={() => void loadVisibleSyllabus()}>
                  Ver temario ya abierto
                </button>
                {visibleSyllabus && visibleSyllabus.length === 0 && (
                  <p className="empty-state">No hay temas abiertos para este grupo por ahora.</p>
                )}
                {visibleSyllabus &&
                  visibleSyllabus.map((b) => (
                    <div key={b.syllabus_id} className="stack-md">
                      <h3>{b.syllabus_title}</h3>
                      {b.items.map((it) => (
                        <div key={it.id} className="item-box">
                          <h4>{it.title}</h4>
                          {it.body && <pre className="pre-wrap">{it.body}</pre>}
                          <p className="muted">
                            Abierto desde: {new Date(it.opens_at).toLocaleString()}
                          </p>
                        </div>
                      ))}
                    </div>
                  ))}
              </div>
            )}

            {me.role === "formador" && (
              <>
                <div className="card">
                  <h2>Panel formador</h2>
                  <p className="muted">
                    Consulta rendimiento y detecta artículos con más fallos. Filtra la lista de
                    alumnos por la convocatoria que hayan declarado en su cuenta.
                  </p>
                  <button type="button" onClick={() => void loadDashboard()}>
                    Ver resumen por grupos
                  </button>
                  {dash && dash.length > 0 && (
                    <p>
                      <label>
                        Filtrar alumnos por convocatoria
                        <select
                          value={trainerConvocatoriaFilter}
                          onChange={(e) => setTrainerConvocatoriaFilter(e.target.value)}
                        >
                          <option value={TRAINER_FILTER_ALL}>Todas</option>
                          <option value={TRAINER_FILTER_NONE}>Sin declarar</option>
                          {trainerConvocatoriaOptions.map((id) => (
                            <option key={id} value={id}>
                              {id}
                            </option>
                          ))}
                        </select>
                      </label>
                    </p>
                  )}
                  {dash && dash.length === 0 && (
                    <p className="empty-state">Todavía no hay actividad registrada en tus grupos.</p>
                  )}
                  {filteredTrainerDash &&
                    filteredTrainerDash.length === 0 &&
                    dash &&
                    dash.length > 0 && (
                      <p className="empty-state">
                        Ningún alumno coincide con este filtro de convocatoria.
                      </p>
                    )}
                  {filteredTrainerDash &&
                    filteredTrainerDash.map((g) => (
                      <div key={g.group_id} className="stack-md">
                        <h3>{g.group_name}</h3>
                        <ul>
                          {g.members.map((m) => (
                            <li key={m.user_id}>
                              <span className="mono">{m.email}</span>
                              {m.convocatoria_id ? (
                                <span className="muted">
                                  {" "}
                                  · conv. <span className="mono">{m.convocatoria_id}</span>
                                </span>
                              ) : (
                                <span className="muted"> · convocatoria sin declarar</span>
                              )}
                              {": "}
                              {m.attempts_total} intentos, acierto {(m.accuracy * 100).toFixed(1)}%
                            </li>
                          ))}
                        </ul>
                        {trainerConvocatoriaFilter === TRAINER_FILTER_ALL &&
                          g.weak_articles.length > 0 && (
                            <p>
                              Artículos con más fallos:{" "}
                              {g.weak_articles.map((w) => `${w[0]} (${w[1]})`).join(", ")}
                            </p>
                          )}
                        {trainerConvocatoriaFilter !== TRAINER_FILTER_ALL &&
                          g.weak_articles.length > 0 && (
                            <p className="muted">
                              Artículos débiles ocultos con filtro activo (solo tienen sentido con «Todas»
                              las convocatorias).
                            </p>
                          )}
                      </div>
                    ))}
                </div>
                <div className="card">
                  <h2>Temario y calendario (por grupo)</h2>
                  <p className="actions">
                    <input
                      placeholder="Nombre del nuevo grupo"
                      value={newGroupName}
                      onChange={(e) => setNewGroupName(e.target.value)}
                    />
                    <button type="button" onClick={() => void createTrainerGroup()}>
                      Crear grupo
                    </button>
                  </p>
                  <button type="button" onClick={() => void loadTrainerGroups()}>
                    Cargar mis grupos
                  </button>
                  {trainerGroups && trainerGroups.length > 0 && (
                    <p>
                      <label>
                        Grupo
                        <select
                          value={syllabusGroupId}
                          onChange={(e) => setSyllabusGroupId(e.target.value)}
                        >
                          {trainerGroups.map((g) => (
                            <option key={g.id} value={g.id}>
                              {g.name}
                            </option>
                          ))}
                        </select>
                      </label>
                    </p>
                  )}
                  <p className="actions">
                    <input
                      placeholder="Título del temario"
                      value={newSyllabusTitle}
                      onChange={(e) => setNewSyllabusTitle(e.target.value)}
                    />
                    <button type="button" onClick={() => void createSyllabus()}>
                      Crear temario
                    </button>
                  </p>
                  <button type="button" onClick={() => void loadSyllabi()}>
                    Listar temarios del grupo
                  </button>
                  {syllabi && syllabi.length > 0 && (
                    <p>
                      <label>
                        Temario activo
                        <select
                          value={activeSyllabusId}
                          onChange={(e) => setActiveSyllabusId(e.target.value)}
                        >
                          {syllabi.map((s) => (
                            <option key={s.id} value={s.id}>
                              {s.title}
                            </option>
                          ))}
                        </select>
                      </label>
                    </p>
                  )}
                  <p>
                    <input
                      placeholder="Título del tema"
                      value={newItemTitle}
                      onChange={(e) => setNewItemTitle(e.target.value)}
                    />
                  </p>
                  <p>
                    <textarea
                      placeholder="Contenido (opcional)"
                      value={newItemBody}
                      onChange={(e) => setNewItemBody(e.target.value)}
                      rows={3}
                    />
                  </p>
                  <div className="actions">
                    <button type="button" onClick={() => void createItem()}>
                      Añadir tema
                    </button>
                    <button type="button" onClick={() => void loadItems()}>
                      Listar temas
                    </button>
                  </div>
                  {items && items.length > 0 && (
                    <div className="stack-md">
                      <p>
                        <label>
                          Programar apertura para ítem ID
                          <select
                            value={scheduleItemId}
                            onChange={(e) => setScheduleItemId(e.target.value)}
                          >
                            <option value="">-</option>
                            {items.map((it) => (
                              <option key={it.id} value={it.id}>
                                {it.id}: {it.title}
                              </option>
                            ))}
                          </select>
                        </label>
                      </p>
                      <p>
                        <label>
                          Fecha y hora local de apertura
                          <input
                            type="datetime-local"
                            value={scheduleOpensLocal}
                            onChange={(e) => setScheduleOpensLocal(e.target.value)}
                          />
                        </label>
                      </p>
                      <button type="button" onClick={() => void saveSchedule()}>
                        Guardar apertura
                      </button>
                    </div>
                  )}
                </div>
              </>
            )}

            {me.role === "administrador" && (
              <div className="card">
                <h2>Panel administración</h2>
                <p className="muted">Gestión de itinerarios, activaciones y resumen global.</p>
                <div className="actions">
                  <button type="button" onClick={() => void loadAdminTracks()}>
                    Cargar itinerarios
                  </button>
                  <button type="button" onClick={() => void loadAdminStats()}>
                    Estadísticas por grupo
                  </button>
                  <button type="button" onClick={() => void loadEntitlements()}>
                    Activaciones formadores
                  </button>
                </div>
                <h3>Nuevo itinerario</h3>
                <p>
                  <input
                    placeholder="slug"
                    value={newTrackSlug}
                    onChange={(e) => setNewTrackSlug(e.target.value)}
                  />
                </p>
                <p>
                  <input
                    placeholder="Título"
                    value={newTrackTitle}
                    onChange={(e) => setNewTrackTitle(e.target.value)}
                  />
                </p>
                <p className="actions">
                  <label>
                    Administración
                    <select
                      value={newTrackLevel}
                      onChange={(e) => setNewTrackLevel(e.target.value)}
                    >
                      <option value="estatal">estatal</option>
                      <option value="autonomica">autonómica</option>
                      <option value="local">local</option>
                    </select>
                  </label>
                  <label className="checkbox-inline">
                    <input
                      type="checkbox"
                      checked={newTrackPublished}
                      onChange={(e) => setNewTrackPublished(e.target.checked)}
                    />
                    Publicado
                  </label>
                </p>
                <button type="button" onClick={() => void createTrack()}>
                  Crear itinerario
                </button>
                {adminTracks && adminTracks.length === 0 && (
                  <p className="empty-state">No hay itinerarios creados aún.</p>
                )}
                {adminTracks && adminTracks.length > 0 && (
                  <div className="table-wrap stack-md">
                    <table className="data-table">
                      <thead>
                        <tr>
                          <th>Título</th>
                          <th>Nivel</th>
                          <th>Estado</th>
                          <th>ID</th>
                        </tr>
                      </thead>
                      <tbody>
                        {adminTracks.map((t) => (
                          <tr key={t.id}>
                            <td>
                              <strong>{t.title}</strong>
                              <div className="muted mono">{t.slug}</div>
                            </td>
                            <td>{t.administration_level}</td>
                            <td>
                              <span
                                className={`badge ${
                                  t.is_published ? "badge-success" : "badge-muted"
                                }`}
                              >
                                {t.is_published ? "Publicado" : "Borrador"}
                              </span>
                            </td>
                            <td className="mono">{t.id}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
                <h3>Activar itinerario a formador</h3>
                <p className="actions">
                  <input
                    placeholder="email formador"
                    value={grantEmail}
                    onChange={(e) => setGrantEmail(e.target.value)}
                  />
                  <input
                    placeholder="track id"
                    value={grantTrackId}
                    onChange={(e) => setGrantTrackId(e.target.value)}
                  />
                  <button type="button" onClick={() => void grantEntitlement()}>
                    Activar
                  </button>
                </p>
                {entitlements && entitlements.length === 0 && (
                  <p className="empty-state">No hay activaciones activas en este momento.</p>
                )}
                {entitlements && entitlements.length > 0 && (
                  <div className="table-wrap stack-md">
                    <table className="data-table">
                      <thead>
                        <tr>
                          <th>Formador</th>
                          <th>Itinerario</th>
                          <th>Acción</th>
                        </tr>
                      </thead>
                      <tbody>
                        {entitlements.map((e) => (
                          <tr key={e.id}>
                            <td>{e.trainer_email}</td>
                            <td>
                              <strong>{e.track_title}</strong>
                              <div className="muted mono">{e.track_slug}</div>
                            </td>
                            <td>
                              <button
                                type="button"
                                className="btn-ghost"
                                onClick={() => void revokeEntitlement(e.trainer_id, e.track_id)}
                              >
                                Quitar
                              </button>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
                {adminStats && (
                  <div className="stack-md">
                    <h3>Resumen global</h3>
                    {adminStats.length === 0 && (
                      <p className="empty-state">Aún no hay estadísticas globales disponibles.</p>
                    )}
                    {adminStats.map((g) => (
                      <div key={g.group_id} className="item-box">
                        <strong>{g.group_name}</strong> - formador {g.owner_email}
                        <div className="table-wrap stack-md">
                          <table className="data-table">
                            <thead>
                              <tr>
                                <th>Alumno</th>
                                <th>Convocatoria</th>
                                <th>Intentos</th>
                                <th>Acierto</th>
                              </tr>
                            </thead>
                            <tbody>
                              {g.members.map((m) => (
                                <tr key={m.user_id}>
                                  <td>{m.email}</td>
                                  <td className="mono">{m.convocatoria_id ?? "—"}</td>
                                  <td>{m.attempts_total}</td>
                                  <td>{(m.accuracy * 100).toFixed(1)}%</td>
                                </tr>
                              ))}
                            </tbody>
                          </table>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>
            )}
          </div>

          {err && <p className="error">{err}</p>}
        </>
      )}
    </main>
  );
}
