import { useAdmin, type AdminSection } from "../application/useAdmin";
import { FAMILIA_LABEL, NIVEL_LABEL } from "../domain/catalogFilter";
import { STAGE_LABELS, stageBadgeClass } from "../../../shared/convocatoriaMeta";

export function AdminPanel({
  token,
  section,
  setErr,
}: {
  token: string;
  section: AdminSection;
  setErr: (value: string | null) => void;
}) {
  const a = useAdmin(token, section, setErr);

  if (section === "catalogo") {
    return (
      <section className="workspace-section">
        <div className="section-header">
          <div>
            <h2>Catálogo de cuerpos y escalas</h2>
            <p className="muted">
              {a.catalog
                ? `${a.catalog.alcance} Consultado el ${a.catalog.consultado}. ${a.catalog.total} cuerpos en el catálogo.`
                : "Cargando catálogo oficial de cuerpos y formas de acceso..."}
            </p>
          </div>
          <button type="button" className="btn-secondary" onClick={() => void a.loadCatalog()}>
            Actualizar
          </button>
        </div>

        {a.catalog && (
          <div className="card">
            <div className="catalog-filters">
              <label>
                Buscar
                <input
                  value={a.catalogQuery}
                  onChange={(e) => a.setCatalogQuery(e.target.value)}
                  placeholder="Nombre, código u órgano"
                />
              </label>
              <label>
                Familia
                <select
                  value={a.catalogFamilia}
                  onChange={(e) => a.setCatalogFamilia(e.target.value)}
                >
                  <option value="">Todas</option>
                  {a.catalogFamilias.map((familia) => (
                    <option key={familia} value={familia}>
                      {FAMILIA_LABEL[familia] ?? familia}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                Nivel
                <select value={a.catalogNivel} onChange={(e) => a.setCatalogNivel(e.target.value)}>
                  <option value="">Todos</option>
                  {a.catalogNiveles.map((nivel) => (
                    <option key={nivel} value={nivel}>
                      {NIVEL_LABEL[nivel] ?? nivel}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                Grupo
                <select value={a.catalogGrupo} onChange={(e) => a.setCatalogGrupo(e.target.value)}>
                  <option value="">Todos</option>
                  {a.catalogGrupos.map((grupo) => (
                    <option key={grupo} value={grupo}>
                      {grupo}
                    </option>
                  ))}
                </select>
              </label>
            </div>

            <p className="muted">
              {a.filteredCuerpos.length} cuerpos o categorías con este filtro.
              {a.catalog.fuera_de_este_catalogo.length > 0 &&
                ` Fuera de este catálogo: ${a.catalog.fuera_de_este_catalogo.join("; ")}.`}
            </p>

            {a.filteredCuerpos.length === 0 ? (
              <p className="empty-state">Ningún cuerpo coincide con la búsqueda.</p>
            ) : (
              <div className="master-detail">
                <div className="table-wrap master-pane">
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Cuerpo o categoría</th>
                        <th>Grupo</th>
                        <th>Familia</th>
                        <th>Itinerario</th>
                      </tr>
                    </thead>
                    <tbody>
                      {a.filteredCuerpos.map((cuerpo) => (
                        <tr
                          key={cuerpo.id}
                          className={
                            a.selectedCuerpo?.id === cuerpo.id ? "catalog-row-active" : undefined
                          }
                        >
                          <td>
                            <button
                              type="button"
                              className="btn-link"
                              onClick={() => a.setCatalogSelectedId(cuerpo.id)}
                            >
                              {cuerpo.nombre}
                            </button>
                            <div className="muted mono">
                              {cuerpo.codigo ? `Código ${cuerpo.codigo}` : "Sin código en la OEP"}
                            </div>
                          </td>
                          <td>{cuerpo.grupo ?? "—"}</td>
                          <td>{FAMILIA_LABEL[cuerpo.familia] ?? cuerpo.familia}</td>
                          <td>
                            <span
                              className={`badge ${
                                cuerpo.track_id
                                  ? cuerpo.track_published
                                    ? "badge-success"
                                    : "badge-warn"
                                  : "badge-muted"
                              }`}
                            >
                              {cuerpo.track_id
                                ? cuerpo.track_published
                                  ? "Publicado"
                                  : "Borrador"
                                : "Sin añadir"}
                            </span>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>

                {a.selectedCuerpo && (
                  <aside className="item-box detail-pane catalog-detail">
                    <h3>{a.selectedCuerpo.nombre}</h3>
                    <p className="muted">
                      {FAMILIA_LABEL[a.selectedCuerpo.familia] ?? a.selectedCuerpo.familia}
                      {a.selectedCuerpo.grupo ? ` · Grupo ${a.selectedCuerpo.grupo}` : ""}
                      {a.selectedCuerpo.codigo ? ` · Código ${a.selectedCuerpo.codigo}` : ""}
                      {` · ${NIVEL_LABEL[a.selectedCuerpo.nivel] ?? a.selectedCuerpo.nivel}`}
                    </p>
                    <p>
                      <span className="muted">Órgano: </span>
                      {a.selectedCuerpo.organo}
                    </p>
                    <p>
                      <span className="muted">Titulación: </span>
                      {a.selectedCuerpo.titulacion}
                    </p>
                    <p>
                      <span className="muted">Acceso: </span>
                      {a.selectedCuerpo.acceso}
                    </p>
                    {a.selectedCuerpo.nota && <p>{a.selectedCuerpo.nota}</p>}
                    <p>
                      <a href={a.selectedCuerpo.enlace} target="_blank" rel="noopener noreferrer">
                        Fuente oficial ↗
                      </a>
                    </p>
                    {a.selectedCuerpo.preparable ? (
                      <button
                        type="button"
                        className="btn-primary stack-md"
                        disabled={
                          a.catalogBusyId === a.selectedCuerpo.id ||
                          a.selectedCuerpo.track_id !== null
                        }
                        onClick={() => void a.addCuerpo(a.selectedCuerpo!.id)}
                      >
                        {a.selectedCuerpo.track_id
                          ? a.selectedCuerpo.track_published
                            ? "Ya publicado como itinerario"
                            : "Ya añadido en borrador"
                          : "Añadir para preparar"}
                      </button>
                    ) : (
                      <p className="muted">
                        Esta ficha agrupa varias subescalas. Añade la subescala concreta para
                        prepararla.
                      </p>
                    )}
                  </aside>
                )}
              </div>
            )}
          </div>
        )}
      </section>
    );
  }

  if (section === "itinerarios") {
    return (
      <section className="workspace-section">
        <div className="section-header">
          <div>
            <h2>Itinerarios de oposición</h2>
            <p className="muted">
              Crea nuevos itinerarios y controla cuáles están publicados para formadores.
            </p>
          </div>
          <button type="button" className="btn-secondary" onClick={() => void a.loadTracks()}>
            Actualizar
          </button>
        </div>

        <div className="card">
          <h3>Nuevo itinerario</h3>
          <div className="form-row">
            <label>
              Slug
              <input
                placeholder="p. ej. age-administrativo-libre"
                value={a.newTrackSlug}
                onChange={(e) => a.setNewTrackSlug(e.target.value)}
                className="mono"
              />
            </label>
            <label>
              Título
              <input
                placeholder="Nombre del itinerario"
                value={a.newTrackTitle}
                onChange={(e) => a.setNewTrackTitle(e.target.value)}
              />
            </label>
            <label className="field-narrow">
              Administración
              <select value={a.newTrackLevel} onChange={(e) => a.setNewTrackLevel(e.target.value)}>
                <option value="estatal">Estatal</option>
                <option value="autonomica">Autonómica</option>
                <option value="local">Local</option>
              </select>
            </label>
            <label className="checkbox-inline field-action">
              <input
                type="checkbox"
                checked={a.newTrackPublished}
                onChange={(e) => a.setNewTrackPublished(e.target.checked)}
              />
              Publicado
            </label>
            <div className="field-action">
              <button type="button" className="btn-primary" onClick={() => void a.addTrack()}>
                Crear itinerario
              </button>
            </div>
          </div>
        </div>

        <div className="card stack-md">
          <h3>Itinerarios registrados</h3>
          {a.adminTracks && a.adminTracks.length === 0 && (
            <p className="empty-state">No hay itinerarios creados aún.</p>
          )}
          {a.adminTracks && a.adminTracks.length > 0 && (
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>ID</th>
                    <th>Título y slug</th>
                    <th>Nivel</th>
                    <th>Estado</th>
                    <th>Acción</th>
                  </tr>
                </thead>
                <tbody>
                  {a.adminTracks.map((t) => (
                    <tr key={t.id}>
                      <td className="mono">{t.id}</td>
                      <td>
                        <strong>{t.title}</strong>
                        <div className="muted mono">{t.slug}</div>
                      </td>
                      <td>{t.administration_level}</td>
                      <td>
                        <span
                          className={`badge ${t.is_published ? "badge-success" : "badge-muted"}`}
                        >
                          {t.is_published ? "Publicado" : "Borrador"}
                        </span>
                      </td>
                      <td>
                        <button
                          type="button"
                          className={t.is_published ? "btn-ghost" : "btn-secondary"}
                          disabled={a.trackBusyId === t.id}
                          onClick={() => void a.toggleTrackPublished(t)}
                        >
                          {t.is_published ? "Pasar a borrador" : "Publicar"}
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </section>
    );
  }

  if (section === "activaciones") {
    return (
      <section className="workspace-section">
        <div className="section-header">
          <div>
            <h2>Activaciones a formadores</h2>
            <p className="muted">
              Autoriza qué itinerarios publicados puede gestionar cada formador.
            </p>
          </div>
          <button type="button" className="btn-secondary" onClick={() => void a.loadGrants()}>
            Actualizar
          </button>
        </div>

        <div className="card">
          <h3>Activar itinerario a formador</h3>
          <div className="form-row">
            <label>
              Correo del formador
              <input
                placeholder="formador@example.com"
                value={a.grantEmail}
                onChange={(e) => a.setGrantEmail(e.target.value)}
              />
            </label>
            <label>
              Itinerario
              {a.adminTracks && a.adminTracks.length > 0 ? (
                <select
                  value={a.grantTrackId}
                  onChange={(e) => a.setGrantTrackId(e.target.value)}
                >
                  <option value="">Selecciona un itinerario...</option>
                  {a.adminTracks.map((t) => (
                    <option key={t.id} value={t.id}>
                      #{t.id} · {t.title} {t.is_published ? "" : "(borrador)"}
                    </option>
                  ))}
                </select>
              ) : (
                <input
                  placeholder="ID de itinerario"
                  value={a.grantTrackId}
                  onChange={(e) => a.setGrantTrackId(e.target.value)}
                />
              )}
            </label>
            <div className="field-action">
              <button type="button" className="btn-primary" onClick={() => void a.grant()}>
                Activar
              </button>
            </div>
          </div>
        </div>

        <div className="card stack-md">
          <h3>Activaciones vigentes</h3>
          {a.entitlements && a.entitlements.length === 0 && (
            <p className="empty-state">No hay activaciones activas en este momento.</p>
          )}
          {a.entitlements && a.entitlements.length > 0 && (
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Formador</th>
                    <th>Itinerario</th>
                    <th>Acción</th>
                  </tr>
                </thead>
                <tbody>
                  {a.entitlements.map((e) => (
                    <tr key={e.id}>
                      <td className="mono">{e.trainer_email}</td>
                      <td>
                        <strong>{e.track_title}</strong>
                        <div className="muted mono">{e.track_slug}</div>
                      </td>
                      <td>
                        <button
                          type="button"
                          className="btn-ghost"
                          onClick={() => void a.revoke(e.trainer_id, e.track_id)}
                        >
                          Revocar
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </section>
    );
  }

  return (
    <section className="workspace-section">
      <div className="section-header">
        <div>
          <h2>Estadísticas globales por grupo</h2>
          <p className="muted">Actividad agregada de todos los grupos y formadores.</p>
        </div>
        <button type="button" className="btn-secondary" onClick={() => void a.loadStats()}>
          Actualizar
        </button>
      </div>

      {a.adminStats && a.adminStats.length === 0 && (
        <div className="card">
          <p className="empty-state">Aún no hay estadísticas globales disponibles.</p>
        </div>
      )}

      {a.adminStats &&
        a.adminStats.map((g) => (
          <div key={g.group_id} className="card stack-md">
            <div className="section-header">
              <div>
                <h3>{g.group_name}</h3>
                <p className="muted">
                  Formador: <span className="mono">{g.owner_email}</span>
                </p>
              </div>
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
                        <div className="mono">{m.convocatoria_id ?? "—"}</div>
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
          </div>
        ))}
    </section>
  );
}
