import { TRAINER_FILTER_ALL, TRAINER_FILTER_NONE } from "../domain/convocatoriaFilter";
import { useTrainer, type TrainerSection } from "../application/useTrainer";
import { TopicBody } from "../../../shared/ui/TopicBody";
import { STAGE_LABELS, stageBadgeClass } from "../../../shared/convocatoriaMeta";

export function TrainerPanel({
  token,
  section,
  setErr,
}: {
  token: string;
  section: TrainerSection;
  setErr: (value: string | null) => void;
}) {
  const t = useTrainer(token, section, setErr);

  if (section === "resumen") {
    return (
      <section className="workspace-section">
        <div className="section-header">
          <div>
            <h2>Resumen y rendimiento de grupos</h2>
            <p className="muted">
              Consulta el progreso de tus alumnos, filtra por convocatoria y detecta artículos con
              más fallos.
            </p>
          </div>
          <button type="button" className="btn-secondary" onClick={() => void t.loadDashboard()}>
            Actualizar
          </button>
        </div>

        {t.dash && t.dash.length > 0 && (
          <div className="card">
            <div className="form-row">
              <label className="field-medium">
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
            </div>
          </div>
        )}

        {t.dash && t.dash.length === 0 && (
          <div className="card">
            <p className="empty-state">Todavía no hay actividad registrada en tus grupos.</p>
          </div>
        )}

        {t.filteredTrainerDash &&
          t.filteredTrainerDash.length === 0 &&
          t.dash &&
          t.dash.length > 0 && (
            <div className="card stack-md">
              <p className="empty-state">
                Ningún alumno coincide con este filtro de convocatoria.
              </p>
            </div>
          )}

        {t.filteredTrainerDash &&
          t.filteredTrainerDash.map((g) => (
            <div key={g.group_id} className="card stack-md">
              <div className="section-header">
                <h3>{g.group_name}</h3>
                <span className="badge badge-muted">{g.members.length} alumnos</span>
              </div>
              <div className="table-wrap">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Alumno</th>
                      <th>Convocatoria</th>
                      <th>Estado administrativo</th>
                      <th>Intentos</th>
                      <th>Acierto</th>
                    </tr>
                  </thead>
                  <tbody>
                    {g.members.map((m) => (
                      <tr key={m.user_id}>
                        <td className="mono">{m.email}</td>
                        <td>
                          <div className="mono">{m.convocatoria_id ?? "Sin declarar"}</div>
                          {m.convocatoria_title && (
                            <div className="muted">{m.convocatoria_title}</div>
                          )}
                        </td>
                        <td>
                          {m.convocatoria_stage ? (
                            <span className={`badge ${stageBadgeClass(m.convocatoria_stage)}`}>
                              {STAGE_LABELS[m.convocatoria_stage]}
                            </span>
                          ) : (
                            <span className="muted">—</span>
                          )}
                        </td>
                        <td>{m.attempts_total}</td>
                        <td>{(m.accuracy * 100).toFixed(1)}%</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              {t.trainerConvocatoriaFilter === TRAINER_FILTER_ALL &&
                g.weak_articles.length > 0 && (
                  <p className="stack-md">
                    <strong>Artículos con más fallos:</strong>{" "}
                    {g.weak_articles.map((w) => `${w[0]} (${w[1]})`).join(" · ")}
                  </p>
                )}
              {t.trainerConvocatoriaFilter !== TRAINER_FILTER_ALL &&
                g.weak_articles.length > 0 && (
                  <p className="muted stack-md">
                    Artículos débiles ocultos con filtro activo (disponibles con «Todas»).
                  </p>
                )}
            </div>
          ))}
      </section>
    );
  }

  if (section === "grupos") {
    const selectedGroup = t.trainerGroups?.find((g) => String(g.id) === t.syllabusGroupId) ?? null;

    return (
      <section className="workspace-section">
        <div className="section-header">
          <div>
            <h2>Grupos y alumnos</h2>
            <p className="muted">Crea grupos de estudio y añade opositores registrados.</p>
          </div>
          <button type="button" className="btn-secondary" onClick={() => void t.loadGroups()}>
            Actualizar
          </button>
        </div>

        <div className="card">
          <h3>Crear nuevo grupo</h3>
          <div className="form-row">
            <label>
              Nombre del grupo
              <input
                placeholder="p. ej. TAI Mañana 2026"
                value={t.newGroupName}
                onChange={(e) => t.setNewGroupName(e.target.value)}
              />
            </label>
            <label>
              Itinerario (opcional)
              <select
                value={t.newGroupTrackId}
                onChange={(e) => t.setNewGroupTrackId(e.target.value)}
              >
                <option value="">Sin asignar</option>
                {t.tracks.map((tr) => (
                  <option key={tr.id} value={tr.id}>
                    {tr.title}
                  </option>
                ))}
              </select>
            </label>
            <div className="field-action">
              <button
                type="button"
                className="btn-primary"
                onClick={() => void t.createTrainerGroup()}
              >
                Crear grupo
              </button>
            </div>
          </div>
        </div>

        <div className="master-detail stack-md">
          <div className="card master-pane">
            <h3>Mis grupos</h3>
            {t.trainerGroups && t.trainerGroups.length === 0 && (
              <p className="empty-state">Todavía no has creado ningún grupo.</p>
            )}
            {t.trainerGroups && t.trainerGroups.length > 0 && (
              <div className="table-wrap">
                <table className="data-table">
                  <thead>
                    <tr>
                      <th>Grupo</th>
                      <th>Etiqueta temario</th>
                    </tr>
                  </thead>
                  <tbody>
                    {t.trainerGroups.map((g) => (
                      <tr
                        key={g.id}
                        className={
                          String(g.id) === t.syllabusGroupId ? "catalog-row-active" : undefined
                        }
                      >
                        <td>
                          <button
                            type="button"
                            className="btn-link"
                            onClick={() => t.setSyllabusGroupId(String(g.id))}
                          >
                            {g.name}
                          </button>
                        </td>
                        <td className="muted">{g.syllabus_label}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          <div className="card detail-pane">
            <h3>{selectedGroup ? `Alumnos de ${selectedGroup.name}` : "Selecciona un grupo"}</h3>
            {selectedGroup && (
              <>
                <div className="form-row">
                  <label>
                    Añadir opositor por correo
                    <input
                      placeholder="opositor@example.com"
                      value={t.newMemberEmail}
                      onChange={(e) => t.setNewMemberEmail(e.target.value)}
                    />
                  </label>
                  <div className="field-action">
                    <button
                      type="button"
                      className="btn-primary"
                      onClick={() => void t.inviteMember()}
                    >
                      Añadir
                    </button>
                  </div>
                </div>
                {t.members && t.members.length === 0 && (
                  <p className="empty-state">Este grupo todavía no tiene alumnos.</p>
                )}
                {t.members && t.members.length > 0 && (
                  <div className="table-wrap stack-md">
                    <table className="data-table">
                      <thead>
                        <tr>
                          <th>Correo</th>
                          <th>Alta</th>
                        </tr>
                      </thead>
                      <tbody>
                        {t.members.map((m) => (
                          <tr key={m.id}>
                            <td className="mono">{m.user_email ?? `Usuario #${m.user_id}`}</td>
                            <td className="muted">
                              {new Date(m.joined_at).toLocaleDateString()}
                            </td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </>
            )}
          </div>
        </div>
      </section>
    );
  }

  return (
    <section className="workspace-section">
      <div className="section-header">
        <div>
          <h2>Temario y calendario</h2>
          <p className="muted">
            Organiza bloques de estudio por grupo y programa cuándo se abre cada tema a los
            opositores.
          </p>
        </div>
        <button type="button" className="btn-secondary" onClick={() => void t.loadGroups()}>
          Actualizar
        </button>
      </div>

      <div className="card">
        <div className="form-row">
          <label>
            Grupo activo
            <select
              value={t.syllabusGroupId}
              onChange={(e) => t.setSyllabusGroupId(e.target.value)}
            >
              {(!t.trainerGroups || t.trainerGroups.length === 0) && (
                <option value="">Sin grupos</option>
              )}
              {t.trainerGroups?.map((g) => (
                <option key={g.id} value={g.id}>
                  {g.name}
                </option>
              ))}
            </select>
          </label>
          <label>
            Temario activo
            <select
              value={t.activeSyllabusId}
              onChange={(e) => t.setActiveSyllabusId(e.target.value)}
            >
              {(!t.syllabi || t.syllabi.length === 0) && <option value="">Sin temarios</option>}
              {t.syllabi?.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.title}
                </option>
              ))}
            </select>
          </label>
          <label>
            Nuevo temario para este grupo
            <input
              placeholder="Título del nuevo temario"
              value={t.newSyllabusTitle}
              onChange={(e) => t.setNewSyllabusTitle(e.target.value)}
            />
          </label>
          <div className="field-action">
            <button type="button" className="btn-primary" onClick={() => void t.addSyllabus()}>
              Crear temario
            </button>
          </div>
        </div>
      </div>

      <div className="master-detail stack-md">
        <div className="card master-pane">
          <h3>Temas del temario</h3>
          {t.items && t.items.length === 0 && (
            <p className="empty-state">Este temario no tiene temas todavía.</p>
          )}
          {t.items && t.items.length > 0 && (
            <div className="stack-md">
              {t.items.map((it) => (
                <article key={it.id} className="item-box">
                  <div className="section-header">
                    <h4>
                      <span className="mono muted">#{it.id}</span> {it.title}
                    </h4>
                    <button
                      type="button"
                      className="btn-ghost"
                      onClick={() => t.setScheduleItemId(String(it.id))}
                    >
                      Programar
                    </button>
                  </div>
                  {it.body && <TopicBody body={it.body} />}
                </article>
              ))}
            </div>
          )}
        </div>

        <div className="detail-pane">
          <div className="card">
            <h3>Añadir tema</h3>
            <label>
              Título del tema
              <input
                placeholder="p. ej. Tema 1: Constitución Española"
                value={t.newItemTitle}
                onChange={(e) => t.setNewItemTitle(e.target.value)}
              />
            </label>
            <label>
              Contenido (opcional)
              <textarea
                placeholder="Resumen, artículos clave o enlace a normativa..."
                value={t.newItemBody}
                onChange={(e) => t.setNewItemBody(e.target.value)}
                rows={4}
              />
            </label>
            <button
              type="button"
              className="btn-primary stack-md"
              onClick={() => void t.addItem()}
            >
              Añadir tema
            </button>
          </div>

          {t.items && t.items.length > 0 && (
            <div className="card stack-md">
              <h3>Programar apertura</h3>
              <label>
                Tema
                <select
                  value={t.scheduleItemId}
                  onChange={(e) => t.setScheduleItemId(e.target.value)}
                >
                  <option value="">Selecciona tema...</option>
                  {t.items.map((it) => (
                    <option key={it.id} value={it.id}>
                      #{it.id}: {it.title}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                Fecha y hora local de apertura
                <input
                  type="datetime-local"
                  value={t.scheduleOpensLocal}
                  onChange={(e) => t.setScheduleOpensLocal(e.target.value)}
                />
              </label>
              <button
                type="button"
                className="btn-primary stack-md"
                onClick={() => void t.schedule()}
              >
                Guardar apertura
              </button>
              {t.scheduleSavedMsg && <p className="result-box">{t.scheduleSavedMsg}</p>}
            </div>
          )}
        </div>
      </div>
    </section>
  );
}
