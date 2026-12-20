type Props = {
  email: string;
  password: string;
  registerConvocatoria: string;
  err: string | null;
  onEmail: (value: string) => void;
  onPassword: (value: string) => void;
  onRegisterConvocatoria: (value: string) => void;
  onLogin: () => void;
  onRegister: () => void;
};

export function LoginCard(props: Props) {
  return (
    <div className="card auth-card">
      <h2>Sesión</h2>
      <label>
        Email
        <input value={props.email} onChange={(e) => props.onEmail(e.target.value)} />
      </label>
      <label>
        Contraseña
        <input
          type="password"
          value={props.password}
          onChange={(e) => props.onPassword(e.target.value)}
        />
      </label>
      <label>
        Convocatoria (opcional, p. ej. TAI-IL_2025)
        <input
          value={props.registerConvocatoria}
          onChange={(e) => props.onRegisterConvocatoria(e.target.value)}
          placeholder="ID alineado al manifiesto del proyecto"
        />
      </label>
      {props.err && <p className="error">{props.err}</p>}
      <div className="actions">
        <button type="button" className="btn-primary" onClick={props.onLogin}>
          Entrar
        </button>
        <button type="button" className="btn-secondary" onClick={props.onRegister}>
          Registrar opositor
        </button>
      </div>
      <p className="muted">
        Entorno de pruebas activo. Usa las credenciales de desarrollo del equipo.
      </p>
    </div>
  );
}
