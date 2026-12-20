import { TRAINER_FILTER_ALL, TRAINER_FILTER_NONE } from "../domain/convocatoriaFilter";
import { useTrainer } from "../application/useTrainer";

export function TrainerPanel({
  token,
  setErr,
}: {
  token: string;
  setErr: (value: string | null) => void;
}) {
  const t = useTrainer(token, setErr);
  return (
    <>
      <div className="card">
        <h2>Panel formador</h2>
        <p className="muted">
          Consulta rendimiento y detecta artículos con más fallos. Filtra la lista de
          alumnos por la convocatoria que hayan declarado en su cuenta.
        </p>
        <button type="button" onClick={() => void t.loadDashboard()}>
          Ver resumen por grupos
        </button>
        {t.dash && t.dash.length > 0 && (
          <p>
            <label>
              Filtrar alumnos por convocatoria
              <select
                value={t.trainerConvocatoriaFilter}
                onChange={(e) => t.setTrainerConvocatoriaFilter(e.target.value)}
              >
                <option value={TRAINER_FILTER_ALL}>Todas</option>
                <option value={TRAINER_FILTER_NONE}>Sin declarar</option>
                {t.trainerConvocatoriaOptions.map((id) => (
                  <option key={id} value={id}>
                    {id}
                  </option>
                ))}
              </select>
            </label>
          </p>
        )}
        {t.dash && t.dash.length === 0 && (
          <p className="empty-state">Todavía no hay actividad registrada en tus grupos.</p>
        )}
        {t.filteredTrainerDash &&
          t.filteredTrainerDash.length === 0 &&
          t.dash &&
          t.dash.length > 0 && (
            <p className="empty-state">
              Ningún alumno coincide con este filtro de convocatoria.
            </p>
          )}
        {t.filteredTrainerDash &&
          t.filteredTrainerDash.map((g) => (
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
              {t.trainerConvocatoriaFilter === TRAINER_FILTER_ALL &&
                g.weak_articles.length > 0 && (
                  <p>
                    Artículos con más fallos:{" "}
                    {g.weak_articles.map((w) => `${w[0]} (${w[1]})`).join(", ")}
                  </p>
                )}
              {t.trainerConvocatoriaFilter !== TRAINER_FILTER_ALL &&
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
            value={t.newGroupName}
            onChange={(e) => t.setNewGroupName(e.target.value)}
          />
          <button type="button" onClick={() => void t.createTrainerGroup()}>
            Crear grupo
          </button>
        </p>
        <button type="button" onClick={() => void t.loadGroups()}>
          Cargar mis grupos
        </button>
        {t.trainerGroups && t.trainerGroups.length > 0 && (
          <p>
            <label>
              Grupo
              <select
                value={t.syllabusGroupId}
                onChange={(e) => t.setSyllabusGroupId(e.target.value)}
              >
                {t.trainerGroups.map((g) => (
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
            value={t.newSyllabusTitle}
            onChange={(e) => t.setNewSyllabusTitle(e.target.value)}
          />
          <button type="button" onClick={() => void t.addSyllabus()}>
            Crear temario
          </button>
        </p>
        <button type="button" onClick={() => void t.listSyllabi()}>
          Listar temarios del grupo
        </button>
        {t.syllabi && t.syllabi.length > 0 && (
          <p>
            <label>
              Temario activo
              <select
                value={t.activeSyllabusId}
                onChange={(e) => t.setActiveSyllabusId(e.target.value)}
              >
                {t.syllabi.map((s) => (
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
            value={t.newItemTitle}
            onChange={(e) => t.setNewItemTitle(e.target.value)}
          />
        </p>
        <p>
          <textarea
            placeholder="Contenido (opcional)"
            value={t.newItemBody}
            onChange={(e) => t.setNewItemBody(e.target.value)}
            rows={3}
          />
        </p>
        <div className="actions">
          <button type="button" onClick={() => void t.addItem()}>
            Añadir tema
          </button>
          <button type="button" onClick={() => void t.listItems()}>
            Listar temas
          </button>
        </div>
        {t.items && t.items.length > 0 && (
          <div className="stack-md">
            <p>
              <label>
                Programar apertura para ítem ID
                <select
                  value={t.scheduleItemId}
                  onChange={(e) => t.setScheduleItemId(e.target.value)}
                >
                  <option value="">-</option>
                  {t.items.map((it) => (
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
                  value={t.scheduleOpensLocal}
                  onChange={(e) => t.setScheduleOpensLocal(e.target.value)}
                />
              </label>
            </p>
            <button type="button" onClick={() => void t.schedule()}>
              Guardar apertura
            </button>
          </div>
        )}
      </div>
    </>
  );
}
