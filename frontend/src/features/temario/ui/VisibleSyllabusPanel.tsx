import { useVisibleSyllabus } from "../application/useVisibleSyllabus";
import { TopicBody } from "../../../shared/ui/TopicBody";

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
    <section className="workspace-section">
      <div className="section-header">
        <div>
          <h2>Mi temario</h2>
          <p className="muted">
            Contenido ya abierto por calendario en los grupos a los que perteneces.
          </p>
        </div>
        <button
          type="button"
          className="btn-secondary"
          onClick={() => {
            void loadGroups();
            void loadVisible();
          }}
        >
          Actualizar
        </button>
      </div>

      <div className="card">
        {memberGroups && memberGroups.length === 0 && (
          <p className="empty-state">
            Todavía no formas parte de ningún grupo con temario programado.
          </p>
        )}

        {memberGroups && memberGroups.length > 0 && (
          <div className="form-row">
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
          </div>
        )}

        {visibleSyllabus && visibleSyllabus.length === 0 && (
          <p className="empty-state">No hay temas abiertos para este grupo por ahora.</p>
        )}

        {visibleSyllabus &&
          visibleSyllabus.map((b) => (
            <div key={b.syllabus_id} className="stack-md">
              <h3>{b.syllabus_title}</h3>
              {b.items.map((it) => (
                <article key={it.id} className="item-box">
                  <h4>{it.title}</h4>
                  {it.body && <TopicBody body={it.body} />}
                  <p className="muted">
                    Abierto desde: {new Date(it.opens_at).toLocaleString()}
                  </p>
                </article>
              ))}
            </div>
          ))}
      </div>
    </section>
  );
}

