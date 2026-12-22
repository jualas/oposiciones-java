import { useAdmin } from "../application/useAdmin";
import { FAMILIA_LABEL, NIVEL_LABEL } from "../domain/catalogFilter";

export function AdminPanel({
  token,
  setErr,
}: {
  token: string;
  setErr: (value: string | null) => void;
}) {
  const a = useAdmin(token, setErr);
  return (
    <div className="card">
      <h2>Panel administración</h2>
      <p className="muted">
        Catálogo de cuerpos, itinerarios, activaciones y resumen global. Un cuerpo se puede añadir
        aunque no se hayan convocado plazas el último año.
      </p>
      <div className="actions">
        <button type="button" onClick={() => void a.loadCatalog()}>
          Cargar catálogo de cuerpos
        </button>
        <button type="button" onClick={() => void a.loadTracks()}>
          Cargar itinerarios
        </button>
        <button type="button" onClick={() => void a.loadStats()}>
          Estadísticas por grupo
        </button>
        <button type="button" onClick={() => void a.loadGrants()}>
          Activaciones formadores
        </button>
      </div>
      {a.catalog && (
        <div className="stack-md catalog-panel">
          <h3>Cuerpos y forma de acceso</h3>
          <p className="muted">
            {a.catalog.alcance} Consultado el {a.catalog.consultado}. {a.catalog.total} cuerpos en el
            catálogo.
          </p>
          {a.catalog.fuera_de_este_catalogo.length > 0 && (
            <p className="muted">Fuera de este catálogo: {a.catalog.fuera_de_este_catalogo.join("; ")}.</p>
          )}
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
              <select value={a.catalogFamilia} onChange={(e) => a.setCatalogFamilia(e.target.value)}>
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
          <p className="muted">{a.filteredCuerpos.length} cuerpos o categorías con este filtro.</p>
          {a.filteredCuerpos.length === 0 && (
            <p className="empty-state">Ningún cuerpo coincide con la búsqueda.</p>
          )}
          {a.filteredCuerpos.length > 0 && (
            <div className="table-wrap">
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
                      className={a.selectedCuerpo?.id === cuerpo.id ? "catalog-row-active" : undefined}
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
                        {cuerpo.track_id
                          ? cuerpo.track_published
                            ? "Publicado"
                            : "Borrador"
                          : "Sin añadir"}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
          {a.selectedCuerpo && (
            <div className="item-box catalog-detail">
              <strong>{a.selectedCuerpo.nombre}</strong>
              <p>
                {FAMILIA_LABEL[a.selectedCuerpo.familia] ?? a.selectedCuerpo.familia}
                {a.selectedCuerpo.grupo ? ` · Grupo ${a.selectedCuerpo.grupo}` : ""}
                {a.selectedCuerpo.codigo ? ` · Código ${a.selectedCuerpo.codigo}` : ""}
                {` · ${NIVEL_LABEL[a.selectedCuerpo.nivel] ?? a.selectedCuerpo.nivel}`}
              </p>
              <p>
                <span className="muted">Órgano. </span>
                {a.selectedCuerpo.organo}
              </p>
              <p>
                <span className="muted">Titulación. </span>
                {a.selectedCuerpo.titulacion}
              </p>
              <p>
                <span className="muted">Acceso. </span>
                {a.selectedCuerpo.acceso}
              </p>
              {a.selectedCuerpo.nota && <p>{a.selectedCuerpo.nota}</p>}
              <p>
                <a href={a.selectedCuerpo.enlace} target="_blank" rel="noreferrer">
                  Fuente oficial
                </a>
              </p>
              {a.selectedCuerpo.preparable ? (
                <button
                  type="button"
                  disabled={a.catalogBusyId === a.selectedCuerpo.id || a.selectedCuerpo.track_id !== null}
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
                  Esta ficha agrupa varias subescalas. Añade la subescala concreta para prepararla.
                </p>
              )}
            </div>
          )}
        </div>
      )}
      <h3>Nuevo itinerario</h3>
      <p>
        <input
          placeholder="slug"
          value={a.newTrackSlug}
          onChange={(e) => a.setNewTrackSlug(e.target.value)}
        />
      </p>
      <p>
        <input
          placeholder="Título"
          value={a.newTrackTitle}
          onChange={(e) => a.setNewTrackTitle(e.target.value)}
        />
      </p>
      <p className="actions">
        <label>
          Administración
          <select value={a.newTrackLevel} onChange={(e) => a.setNewTrackLevel(e.target.value)}>
            <option value="estatal">estatal</option>
            <option value="autonomica">autonómica</option>
            <option value="local">local</option>
          </select>
        </label>
        <label className="checkbox-inline">
          <input
            type="checkbox"
            checked={a.newTrackPublished}
            onChange={(e) => a.setNewTrackPublished(e.target.checked)}
          />
          Publicado
        </label>
      </p>
      <button type="button" onClick={() => void a.addTrack()}>
        Crear itinerario
      </button>
      {a.adminTracks && a.adminTracks.length === 0 && (
        <p className="empty-state">No hay itinerarios creados aún.</p>
      )}
      {a.adminTracks && a.adminTracks.length > 0 && (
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
              {a.adminTracks.map((t) => (
                <tr key={t.id}>
                  <td>
                    <strong>{t.title}</strong>
                    <div className="muted mono">{t.slug}</div>
                  </td>
                  <td>{t.administration_level}</td>
                  <td>
                    <span className={`badge ${t.is_published ? "badge-success" : "badge-muted"}`}>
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
          value={a.grantEmail}
          onChange={(e) => a.setGrantEmail(e.target.value)}
        />
        <input
          placeholder="track id"
          value={a.grantTrackId}
          onChange={(e) => a.setGrantTrackId(e.target.value)}
        />
        <button type="button" onClick={() => void a.grant()}>
          Activar
        </button>
      </p>
      {a.entitlements && a.entitlements.length === 0 && (
        <p className="empty-state">No hay activaciones activas en este momento.</p>
      )}
      {a.entitlements && a.entitlements.length > 0 && (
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
              {a.entitlements.map((e) => (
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
                      onClick={() => void a.revoke(e.trainer_id, e.track_id)}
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
      {a.adminStats && (
        <div className="stack-md">
          <h3>Resumen global</h3>
          {a.adminStats.length === 0 && (
            <p className="empty-state">Aún no hay estadísticas globales disponibles.</p>
          )}
          {a.adminStats.map((g) => (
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
  );
}
