import type { User, UserRole } from "../../../shared/api/types";
import { roleLabel } from "../domain/roles";

export function Topbar({
  me,
  switchingRole,
  onSwitchRole,
  onLogout,
}: {
  me: User;
  switchingRole?: boolean;
  onSwitchRole?: (role: UserRole) => void;
  onLogout: () => void;
}) {
  const available = me.available_roles ?? [me.role];
  const canSwitch = available.length > 1 && Boolean(onSwitchRole);
  const isAlternateView = me.base_role === "administrador" && me.role !== "administrador";

  return (
    <div className="card topbar">
      <div>
        <p>
          <strong>{me.email}</strong>
          <span className="badge badge-role">{roleLabel[me.role] ?? me.role}</span>
          {isAlternateView && (
            <span className="muted topbar-view-hint">
              (vista activa desde cuenta Administrador)
            </span>
          )}
        </p>
        {me.role === "opositor" && (
          <p className="muted topbar-sub">
            {me.convocatoria_id ? (
              <>
                Tu convocatoria: <span className="mono">{me.convocatoria_id}</span>
              </>
            ) : (
              <>
                Sin convocatoria declarada. Indícala en «Mi convocatoria» para informes e IA.
              </>
            )}
          </p>
        )}
        {me.role === "formador" && (
          <p className="muted topbar-sub">
            Tus alumnos declaran convocatoria en su perfil; filtra por convocatoria en el
            resumen de grupos.
          </p>
        )}
      </div>
      <div className="topbar-actions">
        {canSwitch && onSwitchRole && (
          <div className="role-switcher" role="group" aria-label="Cambiar perfil activo">
            <span className="muted role-switcher-label">Perfil:</span>
            {available.map((role) => (
              <button
                key={role}
                type="button"
                className={
                  role === me.role ? "btn-role-switch btn-role-switch-active" : "btn-role-switch"
                }
                disabled={switchingRole || role === me.role}
                aria-pressed={role === me.role}
                onClick={() => onSwitchRole(role)}
              >
                {roleLabel[role] ?? role}
              </button>
            ))}
          </div>
        )}
        <button type="button" className="btn-ghost" onClick={onLogout}>
          Salir
        </button>
      </div>
    </div>
  );
}

