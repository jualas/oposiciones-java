import { useApiTokens } from "../application/useApiTokens";

export function ApiTokensPanel({
  token,
  setErr,
}: {
  token: string;
  setErr: (value: string | null) => void;
}) {
  const s = useApiTokens(token, setErr);

  return (
    <section className="workspace-section">
      <div className="section-header">
        <div>
          <h2>Tokens personales de API / MCP</h2>
          <p className="muted">
            Crea tokens revocables para conectar clientes MCP o scripts con el alcance de tu cuenta.
            El secreto completo solo se muestra una vez al crearlo.
          </p>
        </div>
        <button type="button" className="btn-secondary" onClick={() => void s.load()}>
          Actualizar
        </button>
      </div>

      <div className="card">
        <h3>Nuevo token</h3>
        <div className="form-row">
          <label>
            Nombre del cliente o uso
            <input
              value={s.name}
              onChange={(e) => s.setName(e.target.value)}
              placeholder="p. ej. Claude MCP formador"
              maxLength={120}
            />
          </label>
          <label className="field-narrow">
            Caducidad (días)
            <select
              value={s.expiresInDays}
              onChange={(e) => s.setExpiresInDays(Number(e.target.value))}
            >
              <option value={7}>7 días</option>
              <option value={15}>15 días</option>
              <option value={30}>30 días</option>
              <option value={60}>60 días</option>
              <option value={90}>90 días</option>
            </select>
          </label>
          <div className="field-action">
            <button type="button" className="btn-primary" onClick={() => void s.create()}>
              Generar token
            </button>
          </div>
        </div>

        {s.justCreated && (
          <div className="token-reveal stack-md">
            <strong>Copia este token ahora: no volverá a mostrarse</strong>
            <div className="token-reveal-row">
              <code className="mono">{s.justCreated.token}</code>
              <button type="button" className="btn-secondary" onClick={() => void s.copyCreated()}>
                {s.copied ? "Copiado" : "Copiar"}
              </button>
            </div>
          </div>
        )}
      </div>

      <div className="card stack-md">
        <h3>Tokens emitidos</h3>
        {s.loading && !s.tokens && <p className="muted">Cargando tokens...</p>}
        {s.tokens && s.tokens.length === 0 && (
          <p className="empty-state">Todavía no has generado ningún token personal.</p>
        )}
        {s.tokens && s.tokens.length > 0 && (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Nombre</th>
                  <th>Prefijo</th>
                  <th>Alcance</th>
                  <th>Último uso</th>
                  <th>Caduca</th>
                  <th>Estado</th>
                  <th>Acción</th>
                </tr>
              </thead>
              <tbody>
                {s.tokens.map((item) => {
                  const expired = new Date(item.expires_at).getTime() <= Date.now();
                  const revoked = Boolean(item.revoked_at);
                  return (
                    <tr key={item.id}>
                      <td>
                        <strong>{item.name}</strong>
                      </td>
                      <td className="mono">{item.token_prefix}…</td>
                      <td>
                        <span className="badge badge-role">{item.scope}</span>
                      </td>
                      <td className="muted">
                        {item.last_used_at ? new Date(item.last_used_at).toLocaleString() : "Nunca"}
                      </td>
                      <td className="muted">{new Date(item.expires_at).toLocaleDateString()}</td>
                      <td>
                        <span
                          className={`badge ${
                            revoked || expired ? "badge-muted" : "badge-success"
                          }`}
                        >
                          {revoked ? "Revocado" : expired ? "Caducado" : "Activo"}
                        </span>
                      </td>
                      <td>
                        {!revoked && (
                          <button
                            type="button"
                            className="btn-ghost"
                            onClick={() => void s.revoke(item.id)}
                          >
                            Revocar
                          </button>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </section>
  );
}
