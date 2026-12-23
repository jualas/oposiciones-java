import { useAssistantConnection } from "../application/useAssistantConnection";
import type { UserRole } from "../../../shared/api/types";

const PROMPTS: Record<UserRole, string[]> = {
  opositor: [
    "Qué temas tengo abiertos y explícame uno de ellos con ejemplos.",
    "Dame una pregunta de práctica de la aplicación y ayúdame a razonarla sin decirme la respuesta.",
    "Repasa mis fallos y explícame el tema, sin revelar la opción correcta.",
  ],
  formador: [
    "Qué preguntas tengo pendientes de revisión.",
    "Resume el temario de uno de mis grupos.",
    "Qué alumnos hay en cada grupo.",
  ],
  administrador: [
    "Qué preguntas están pendientes de revisión.",
    "Resume las estadísticas de los formadores.",
    "Qué activaciones de itinerario hay ahora mismo.",
  ],
};

export function AssistantConnectionPanel({
  token,
  role,
  accountRole,
  setErr,
}: {
  token: string;
  role: UserRole;
  accountRole: UserRole;
  setErr: (value: string | null) => void;
}) {
  const s = useAssistantConnection(token, setErr);
  const switched = role !== accountRole;
  const endpoint = s.config?.endpoint_url ?? null;
  const created = s.justCreated?.token ?? null;

  return (
    <section className="workspace-section">
      <div className="section-header">
        <div>
          <h2>Conectar mi asistente</h2>
          <p className="muted">
            Si ya usas Claude, puedes enlazarlo con tu cuenta. No hace falta saber qué es MCP:
            copia los dos datos y sigue los pasos.
          </p>
        </div>
      </div>

      {switched && (
        <div className="card">
          <p>
            Estás viendo la aplicación con otro perfil. El asistente se conecta con el perfil de tu
            cuenta. Vuelve a Administrador para generar el acceso.
          </p>
        </div>
      )}

      <div className="card stack-md">
        <h3>1. Copia la dirección de tu perfil</h3>
        {s.config && !s.config.endpoint_ready && (
          <p className="muted">
            La dirección pública todavía no está publicada en este servidor. Cuando lo esté,
            aparecerá aquí para copiarla.
          </p>
        )}
        {endpoint && (
          <div className="token-reveal-row">
            <code className="mono">{endpoint}</code>
            <button
              type="button"
              className="btn-secondary"
              onClick={() => void s.copy("url", endpoint)}
            >
              {s.copied === "url" ? "Copiado" : "Copiar"}
            </button>
          </div>
        )}
      </div>

      <div className="card stack-md">
        <h3>2. Crea una clave y cópiala</h3>
        <p className="muted">
          La clave solo se muestra una vez. El asistente la usa para entrar con tu perfil y nada
          más. Puedes desconectarlo cuando quieras.
        </p>
        <div className="form-row">
          <label>
            Nombre para reconocerla
            <input
              value={s.name}
              onChange={(e) => s.setName(e.target.value)}
              placeholder="Claude del móvil"
              maxLength={120}
              disabled={switched}
            />
          </label>
          <label className="field-narrow">
            Caduca en
            <select
              value={s.expiresInDays}
              onChange={(e) => s.setExpiresInDays(Number(e.target.value))}
              disabled={switched}
            >
              <option value={7}>7 días</option>
              <option value={15}>15 días</option>
              <option value={30}>30 días</option>
              <option value={60}>60 días</option>
              <option value={90}>90 días</option>
            </select>
          </label>
          <div className="field-action">
            <button
              type="button"
              className="btn-primary"
              disabled={switched}
              onClick={() => void s.create()}
            >
              Crear clave
            </button>
          </div>
        </div>
        {created && (
          <div className="token-reveal stack-md">
            <strong>Copia esta clave ahora: no volverá a mostrarse</strong>
            <div className="token-reveal-row">
              <code className="mono">{created}</code>
              <button type="button" className="btn-secondary" onClick={() => void s.copy("token", created)}>
                {s.copied === "token" ? "Copiado" : "Copiar clave"}
              </button>
            </div>
            <div className="token-reveal-row">
              <code className="mono">Bearer {created}</code>
              <button
                type="button"
                className="btn-secondary"
                onClick={() => void s.copy("bearer", `Bearer ${created}`)}
              >
                {s.copied === "bearer" ? "Copiado" : "Copiar con Bearer"}
              </button>
            </div>
          </div>
        )}
      </div>

      <div className="card stack-md">
        <h3>3. Pégalo en el chat</h3>
        <div className="connect-grid">
          <article className="connect-card">
            <h4>Claude</h4>
            <ol>
              <li>Abre Claude y entra en Configuración, Conectores.</li>
              <li>Añade un conector personalizado y pega la dirección copiada.</li>
              <li>Elige clave de API. Si pide Authorization Bearer, pega solo la clave.</li>
              <li>Si pide el valor completo de la cabecera, usa el botón «Copiar con Bearer».</li>
              <li>Guarda el conector y prueba una de las frases de abajo.</li>
            </ol>
          </article>
          <article className="connect-card">
            <h4>ChatGPT</h4>
            <p>
              Conectar un servidor propio en ChatGPT está disponible en los planes Business y
              Enterprise, y esos planes piden un inicio de sesión que esta aplicación todavía no
              ofrece. Con una cuenta personal no aparece esa opción.
            </p>
          </article>
          <article className="connect-card">
            <h4>Gemini</h4>
            <p>
              Google limita las apps personalizadas a mayores de 18 años en Estados Unidos, con
              cuenta personal e interfaz en inglés. Desde España esa opción no está disponible.
            </p>
          </article>
        </div>
        <p className="muted">
          Lo que el asistente consulte lo verá también el proveedor del chat. En el perfil opositor
          la aplicación no entrega la respuesta correcta de las preguntas.
        </p>
      </div>

      <div className="card stack-md">
        <h3>Qué puedes pedirle</h3>
        <ul className="prompt-list">
          {PROMPTS[accountRole].map((prompt) => (
            <li key={prompt}>
              <span>{prompt}</span>
              <button type="button" className="btn-ghost" onClick={() => void s.copy(prompt, prompt)}>
                {s.copied === prompt ? "Copiado" : "Copiar"}
              </button>
            </li>
          ))}
        </ul>
      </div>

      <div className="card stack-md">
        <h3>Accesos conectados</h3>
        {s.loading && !s.tokens && <p className="muted">Cargando accesos...</p>}
        {s.tokens && s.tokens.length === 0 && (
          <p className="empty-state">Todavía no has conectado ningún asistente.</p>
        )}
        {s.tokens && s.tokens.length > 0 && (
          <div className="table-wrap">
            <table className="data-table">
              <thead>
                <tr>
                  <th>Nombre</th>
                  <th>Clave</th>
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
                      <td className="muted">
                        {item.last_used_at ? new Date(item.last_used_at).toLocaleString() : "Nunca"}
                      </td>
                      <td className="muted">{new Date(item.expires_at).toLocaleDateString()}</td>
                      <td>
                        <span className={`badge ${revoked || expired ? "badge-muted" : "badge-success"}`}>
                          {revoked ? "Desconectado" : expired ? "Caducado" : "Activo"}
                        </span>
                      </td>
                      <td>
                        {!revoked && (
                          <button type="button" className="btn-ghost" onClick={() => void s.revoke(item.id)}>
                            Desconectar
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
