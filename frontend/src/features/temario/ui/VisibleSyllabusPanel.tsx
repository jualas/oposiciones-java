import { useVisibleSyllabus } from "../application/useVisibleSyllabus";

export function VisibleSyllabusPanel({
  token,
  setErr,
}: {
  token: string;
  setErr: (value: string | null) => void;
}) {
  const {
    memberGroups,
    studentGroupId,
    setStudentGroupId,
    visibleSyllabus,
    loadGroups,
    loadVisible,
  } = useVisibleSyllabus(token, setErr);

  return (
    <div className="card">
      <h2>Temario visible (por calendario)</h2>
      <p className="muted">Solo se muestra el contenido ya abierto para tu grupo.</p>
      <button type="button" onClick={() => void loadGroups()}>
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
      <button type="button" onClick={() => void loadVisible()}>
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
  );
}
