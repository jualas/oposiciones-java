import type {
  ConvocatoriaPhase,
  ConvocatoriaTurn,
  MilestoneKind,
} from "../../../shared/api/types";
import {
  MILESTONE_KIND_LABELS,
  PHASE_LABELS,
  PHASE_ORDER,
  TURN_LABELS,
  formatDateRange,
} from "../../../shared/convocatoriaMeta";
import { useAdminConvocatorias } from "../application/useAdminConvocatorias";

const TURNS: readonly ConvocatoriaTurn[] = [
  "libre",
  "promocion_interna",
  "estabilizacion",
  "discapacidad",
  "otro",
];

const MILESTONE_KINDS: readonly MilestoneKind[] = [
  "publicacion_boe",
  "inicio_instancias",
  "fin_instancias",
  "admitidos_provisionales",
  "fin_subsanacion",
  "admitidos_definitivos",
  "fecha_examen",
  "plantilla_provisional",
  "resultados_provisionales",
  "resultados_definitivos",
  "otro",
];

export function AdminConvocatoriasPanel({
  token,
  setErr,
}: {
  token: string;
  setErr: (value: string | null) => void;
}) {
  const a = useAdminConvocatorias(token, setErr);
  const selected = a.selected;

  return (
    <section className="workspace-section">
      <div className="section-header">
        <div>
          <h2>Convocatorias oficiales e hitos</h2>
          <p className="muted">
            Publica convocatorias ligadas a un itinerario y actualiza sus fases e hitos del BOE para
            que los opositores sigan el calendario en tiempo real.
          </p>
        </div>
        <button type="button" className="btn-secondary" onClick={() => void a.loadAll()}>
          Actualizar
        </button>
      </div>

      <div className="card">
        <h3>Nueva convocatoria</h3>
        <div className="form-row">
          <label>
            Itinerario
            <select value={a.newTrackId} onChange={(e) => a.setNewTrackId(e.target.value)}>
              {a.tracks.length === 0 && <option value="">Sin itinerarios</option>}
              {a.tracks.map((tr) => (
                <option key={tr.id} value={tr.id}>
                  #{tr.id} · {tr.title} {tr.is_published ? "" : "(borrador)"}
                </option>
              ))}
            </select>
          </label>
          <label>
            Código único
            <input
              value={a.newCode}
              onChange={(e) => a.setNewCode(e.target.value)}
              placeholder="p. ej. tai-age-2026-libre"
              className="mono"
              maxLength={120}
            />
          </label>
          <label>
            Título
            <input
              value={a.newTitle}
              onChange={(e) => a.setNewTitle(e.target.value)}
              placeholder="TAI — Ingreso Libre 2026"
              maxLength={300}
            />
          </label>
        </div>

        <div className="form-row stack-md">
          <label className="field-narrow">
            Año
            <input
              type="number"
              min={2000}
              max={2100}
              value={a.newYear}
              onChange={(e) => a.setNewYear(e.target.value)}
            />
          </label>
          <label>
            Turno
            <select
              value={a.newTurn}
              onChange={(e) => a.setNewTurn(e.target.value as ConvocatoriaTurn)}
            >
              {TURNS.map((t) => (
                <option key={t} value={t}>
                  {TURN_LABELS[t]}
                </option>
              ))}
            </select>
          </label>
          <label className="field-narrow">
            Plazas
            <input
              type="number"
              min={0}
              value={a.newSeats}
              onChange={(e) => a.setNewSeats(e.target.value)}
              placeholder="Opcional"
            />
          </label>
          <label>
            Fase actual
            <select
              value={a.newPhase}
              onChange={(e) => a.setNewPhase(e.target.value as ConvocatoriaPhase)}
            >
              {PHASE_ORDER.map((ph) => (
                <option key={ph} value={ph}>
                  {PHASE_LABELS[ph]}
                </option>
              ))}
            </select>
          </label>
        </div>

        <div className="form-row stack-md">
          <label className="field-narrow">
            ID BOE
            <input
              value={a.newBoeId}
              onChange={(e) => a.setNewBoeId(e.target.value)}
              placeholder="BOE-A-2026-..."
              className="mono"
              maxLength={64}
            />
          </label>
          <label>
            URL oficial BOE
            <input
              value={a.newBoeUrl}
              onChange={(e) => a.setNewBoeUrl(e.target.value)}
              placeholder="https://www.boe.es/..."
              maxLength={500}
            />
          </label>
          <label>
            URL Sede / seguimiento
            <input
              value={a.newPortalUrl}
              onChange={(e) => a.setNewPortalUrl(e.target.value)}
              placeholder="https://sede.inap.gob.es/..."
              maxLength={500}
            />
          </label>
          <label className="checkbox-inline field-action">
            <input
              type="checkbox"
              checked={a.newPublished}
              onChange={(e) => a.setNewPublished(e.target.checked)}
            />
            Publicada
          </label>
          <div className="field-action">
            <button
              type="button"
              className="btn-primary"
              disabled={a.busy}
              onClick={() => void a.createConvocatoria()}
            >
              Crear convocatoria
            </button>
          </div>
        </div>
      </div>

      <div className="master-detail stack-md">
        <div className="card master-pane">
          <h3>Convocatorias registradas ({a.convocatorias.length})</h3>
          {a.convocatorias.length === 0 && !a.loading && (
            <p className="empty-state">Todavía no hay convocatorias creadas.</p>
          )}
          {a.convocatorias.length > 0 && (
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Convocatoria</th>
                    <th>Fase</th>
                    <th>Hitos</th>
                    <th>Estado</th>
                  </tr>
                </thead>
                <tbody>
                  {a.convocatorias.map((item) => (
                    <tr
                      key={item.id}
                      className={selected?.id === item.id ? "catalog-row-active" : undefined}
                    >
                      <td>
                        <button
                          type="button"
                          className="btn-link"
                          onClick={() => a.setSelectedId(item.id)}
                        >
                          {item.title}
                        </button>
                        <div className="muted mono">
                          {item.code} · {item.track_title}
                        </div>
                      </td>
                      <td>{PHASE_LABELS[item.phase]}</td>
                      <td>{item.milestones.length}</td>
                      <td>
                        <span
                          className={`badge ${item.is_published ? "badge-success" : "badge-muted"}`}
                        >
                          {item.is_published ? "Publicada" : "Borrador"}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </div>

        {selected && (
          <div className="detail-pane">
            <div className="card">
              <div className="section-header">
                <div>
                  <h3>Editar: {selected.title}</h3>
                  <p className="muted mono">{selected.code}</p>
                </div>
                <div className="actions">
                  {selected.is_published && (
                    <button
                      type="button"
                      className="btn-secondary"
                      disabled={a.busy}
                      onClick={() => void a.unpublishSelected()}
                    >
                      Despublicar
                    </button>
                  )}
                  <button
                    type="button"
                    className="btn-ghost"
                    disabled={a.busy}
                    onClick={() => void a.removeSelected()}
                  >
                    Eliminar convocatoria
                  </button>
                </div>
              </div>

              <div className="form-row stack-md">
                <label>
                  Título
                  <input
                    value={a.editTitle}
                    onChange={(e) => a.setEditTitle(e.target.value)}
                    maxLength={300}
                  />
                </label>
                <label>
                  Fase oficial
                  <select
                    value={a.editPhase}
                    onChange={(e) => a.setEditPhase(e.target.value as ConvocatoriaPhase)}
                  >
                    {PHASE_ORDER.map((ph) => (
                      <option key={ph} value={ph}>
                        {PHASE_LABELS[ph]}
                      </option>
                    ))}
                  </select>
                </label>
                <label>
                  Turno
                  <select
                    value={a.editTurn}
                    onChange={(e) => a.setEditTurn(e.target.value as ConvocatoriaTurn)}
                  >
                    {TURNS.map((t) => (
                      <option key={t} value={t}>
                        {TURN_LABELS[t]}
                      </option>
                    ))}
                  </select>
                </label>
                <label className="field-narrow">
                  Plazas
                  <input
                    type="number"
                    min={0}
                    value={a.editSeats}
                    onChange={(e) => a.setEditSeats(e.target.value)}
                  />
                </label>
              </div>

              <div className="form-row stack-md">
                <label className="field-narrow">
                  ID BOE
                  <input
                    value={a.editBoeId}
                    onChange={(e) => a.setEditBoeId(e.target.value)}
                    className="mono"
                    maxLength={64}
                  />
                </label>
                <label>
                  URL BOE
                  <input
                    value={a.editBoeUrl}
                    onChange={(e) => a.setEditBoeUrl(e.target.value)}
                    maxLength={500}
                  />
                </label>
                <label>
                  URL Sede
                  <input
                    value={a.editPortalUrl}
                    onChange={(e) => a.setEditPortalUrl(e.target.value)}
                    maxLength={500}
                  />
                </label>
                <label className="checkbox-inline field-action">
                  <input
                    type="checkbox"
                    checked={a.editPublished}
                    onChange={(e) => a.setEditPublished(e.target.checked)}
                  />
                  Publicada
                </label>
              </div>

              <div className="form-row stack-md">
                <button
                  type="button"
                  className="btn-primary"
                  disabled={a.busy}
                  onClick={() => void a.saveSelected()}
                >
                  Guardar cambios
                </button>
                {a.savedMsg && <span className="result-box">{a.savedMsg}</span>}
              </div>
            </div>

            <div className="card stack-md">
              <h3>Hitos del calendario oficial ({selected.milestones.length})</h3>
              {selected.milestones.length === 0 ? (
                <p className="muted">Añade abajo los plazos clave (instancias, subsanación, examen…).</p>
              ) : (
                <div className="table-wrap">
                  <table className="data-table">
                    <thead>
                      <tr>
                        <th>Hito</th>
                        <th>Fechas</th>
                        <th>Crítico</th>
                        <th>Acción</th>
                      </tr>
                    </thead>
                    <tbody>
                      {selected.milestones.map((ms) => (
                        <tr key={ms.id}>
                          <td>
                            <strong>{ms.title}</strong>
                            <div className="muted">{MILESTONE_KIND_LABELS[ms.kind]}</div>
                          </td>
                          <td className="mono">{formatDateRange(ms.starts_at, ms.ends_at)}</td>
                          <td>
                            <span
                              className={`badge ${ms.is_critical ? "badge-warn" : "badge-muted"}`}
                            >
                              {ms.is_critical ? "Crítico" : "Normal"}
                            </span>
                          </td>
                          <td>
                            <button
                              type="button"
                              className="btn-ghost"
                              disabled={a.busy}
                              onClick={() => void a.removeMilestone(ms.id)}
                            >
                              Eliminar
                            </button>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )}

              <h4 className="stack-md">Añadir hito</h4>
              <div className="form-row">
                <label>
                  Tipo de hito
                  <select
                    value={a.msKind}
                    onChange={(e) => a.setMsKind(e.target.value as MilestoneKind)}
                  >
                    {MILESTONE_KINDS.map((k) => (
                      <option key={k} value={k}>
                        {MILESTONE_KIND_LABELS[k]}
                      </option>
                    ))}
                  </select>
                </label>
                <label>
                  Título del hito
                  <input
                    value={a.msTitle}
                    onChange={(e) => a.setMsTitle(e.target.value)}
                    placeholder="p. ej. Fin plazo de presentación de instancias"
                    maxLength={200}
                  />
                </label>
              </div>
              <div className="form-row stack-md">
                <label className="field-narrow">
                  Fecha inicio
                  <input
                    type="date"
                    value={a.msStartsAt}
                    onChange={(e) => a.setMsStartsAt(e.target.value)}
                  />
                </label>
                <label className="field-narrow">
                  Fecha fin (opcional)
                  <input
                    type="date"
                    value={a.msEndsAt}
                    onChange={(e) => a.setMsEndsAt(e.target.value)}
                  />
                </label>
                <label>
                  URL resolución (opcional)
                  <input
                    value={a.msOfficialUrl}
                    onChange={(e) => a.setMsOfficialUrl(e.target.value)}
                    placeholder="https://www.boe.es/..."
                    maxLength={500}
                  />
                </label>
              </div>
              <div className="form-row stack-md">
                <label>
                  Nota pública (opcional)
                  <input
                    value={a.msNotes}
                    onChange={(e) => a.setMsNotes(e.target.value)}
                    placeholder="20 días hábiles desde publicación en BOE"
                    maxLength={500}
                  />
                </label>
                <label className="checkbox-inline field-action">
                  <input
                    type="checkbox"
                    checked={a.msCritical}
                    onChange={(e) => a.setMsCritical(e.target.checked)}
                  />
                  Plazo crítico
                </label>
                <div className="field-action">
                  <button
                    type="button"
                    className="btn-primary"
                    disabled={a.busy}
                    onClick={() => void a.addMilestone()}
                  >
                    Añadir hito
                  </button>
                </div>
              </div>
            </div>
          </div>
        )}
      </div>
    </section>
  );
}
