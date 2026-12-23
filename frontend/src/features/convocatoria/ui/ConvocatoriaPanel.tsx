import type { User } from "../../../shared/api/types";
import { useConvocatoria } from "../application/useConvocatoria";

export function ConvocatoriaPanel({
  token,
  me,
  setErr,
  refreshMe,
}: {
  token: string;
  me: User;
  setErr: (value: string | null) => void;
  refreshMe: () => Promise<void>;
}) {
  const {
    convocatoriaInput,
    setConvocatoriaInput,
    convocatoriaHistory,
    saveMyConvocatoria,
    loadHistory,
  } = useConvocatoria(token, me, setErr, refreshMe);

  return (
    <section className="workspace-section">
      <div className="section-header">
        <div>
          <h2>Mi convocatoria</h2>
          <p className="muted">
            Identificador estable para segmentar prácticas, informes y seguimiento por
            convocatoria.
          </p>
        </div>
        <button type="button" className="btn-secondary" onClick={() => void loadHistory()}>
          Actualizar historial
        </button>
      </div>

      <div className="card">
        <div className="form-row">
          <label>
            Convocatoria actual
            <input
              value={convocatoriaInput}
              onChange={(e) => setConvocatoriaInput(e.target.value)}
              placeholder="p. ej. TAI-IL_2025"
              className="mono"
            />
          </label>
          <div className="field-action">
            <button
              type="button"
              className="btn-primary"
              onClick={() => void saveMyConvocatoria()}
            >
              Guardar convocatoria
            </button>
          </div>
        </div>
        {me.convocatoria_set_at && (
          <p className="muted">
            Última actualización: {new Date(me.convocatoria_set_at).toLocaleString()}
          </p>
        )}
      </div>

      <div className="card stack-md">
        <h3>Historial de cambios</h3>
        {convocatoriaHistory && convocatoriaHistory.length > 0 && (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Fecha</th>
                  <th>Origen</th>
                  <th>Cambio</th>
                </tr>
              </thead>
              <tbody>
                {convocatoriaHistory.map((ev) => (
                  <tr key={ev.id}>
                    <td className="muted">{new Date(ev.recorded_at).toLocaleString()}</td>
                    <td>
                      <span className="badge badge-muted">{ev.source}</span>
                    </td>
                    <td className="mono">
                      {ev.previous_convocatoria_id ?? "—"} → {ev.new_convocatoria_id ?? "—"}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        {convocatoriaHistory && convocatoriaHistory.length === 0 && (
          <p className="empty-state">Sin cambios registrados aún.</p>
        )}
      </div>
    </section>
  );
}

