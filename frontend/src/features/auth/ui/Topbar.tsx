import type { User, UserRole } from "../../../shared/api/types";
import { roleLabel } from "../domain/roles";

export function Topbar({
  me,
  switchingRole,
  sidebarOpen,
  onToggleSidebar,
  onSwitchRole,
  onLogout,
}: {
  me: User;
  switchingRole?: boolean;
  sidebarOpen?: boolean;
  onToggleSidebar?: () => void;
  onSwitchRole?: (role: UserRole) => void;
  onLogout: () => void;
}) {
  const available = me.available_roles ?? [me.role];
  const canSwitch = available.length > 1 && Boolean(onSwitchRole);
  const isAlternateView = me.base_role === "administrador" && me.role !== "administrador";

  return (
    <header className="app-topbar">
      <div className="topbar-left">
        {onToggleSidebar && (
          <button
            type="button"
            className="btn-ghost btn-menu-toggle"
            aria-label={sidebarOpen ? "Ocultar menú lateral" : "Mostrar menú lateral"}
            aria-expanded={sidebarOpen}
            title={sidebarOpen ? "Ocultar menú lateral" : "Mostrar menú lateral"}
            onClick={onToggleSidebar}
          >
            ☰
          </button>
        )}
        <span className="brand-title">Oposiciones</span>
        <span className="topbar-divider" aria-hidden="true" />
        <div className="topbar-user">
          <strong>{me.email}</strong>
          <span className="badge badge-role">{roleLabel[me.role] ?? me.role}</span>
          {isAlternateView && (
            <span className="muted topbar-view-hint">Vista desde Administrador</span>
          )}
        </div>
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
    </header>
  );
}


