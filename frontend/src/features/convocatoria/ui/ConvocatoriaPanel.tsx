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
        <button type="button" className="btn-secondary" onClick={() => void loadHistory()}>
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
  );
}
