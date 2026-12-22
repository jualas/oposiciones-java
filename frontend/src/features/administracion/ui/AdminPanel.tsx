import { useAdmin } from "../application/useAdmin";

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
      <p className="muted">Gestión de itinerarios, activaciones y resumen global.</p>
      <div className="actions">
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
