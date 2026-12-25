import { useEffect, useState } from "react";
import { AdminPanel, type AdminSection } from "../features/administracion";
import { AssistantConnectionPanel, LoginCard, Topbar, useSession } from "../features/auth";
import { AdminConvocatoriasPanel, ConvocatoriaPanel } from "../features/convocatoria";
import { TrainerPanel, type TrainerSection } from "../features/formador";
import { PracticePanel } from "../features/practica";
import { QuestionReviewPanel } from "../features/revision";
import { VisibleSyllabusPanel } from "../features/temario";
import type { UserRole } from "../shared/api/types";

type AdminNav = AdminSection | "convocatorias" | "revision" | "asistente";
type TrainerNav = TrainerSection | "revision" | "asistente";
type OpositorNav = "practica" | "temario" | "convocatoria" | "asistente";
type NavKey = AdminNav | TrainerNav | OpositorNav;

interface NavItem {
  key: NavKey;
  label: string;
  hint: string;
}

const NAV_BY_ROLE: Record<UserRole, NavItem[]> = {
  administrador: [
    { key: "catalogo", label: "Catálogo de cuerpos", hint: "Cuerpos y acceso oficial" },
    { key: "itinerarios", label: "Itinerarios", hint: "Publicar y gestionar" },
    { key: "convocatorias", label: "Convocatorias", hint: "Calendario e hitos BOE" },
    { key: "activaciones", label: "Formadores", hint: "Activaciones por itinerario" },
    { key: "estadisticas", label: "Estadísticas", hint: "Resumen global" },
    { key: "revision", label: "Revisión de preguntas", hint: "Cola pending_review" },
    { key: "asistente", label: "Conectar mi asistente", hint: "Claude y otros chats" },
  ],
  formador: [
    { key: "resumen", label: "Resumen de grupos", hint: "Rendimiento y fallos" },
    { key: "grupos", label: "Grupos y alumnos", hint: "Gestión de aulas" },
    { key: "temario", label: "Temario y calendario", hint: "Bloques y aperturas" },
    { key: "revision", label: "Preguntas y revisión", hint: "Crear y aprobar" },
    { key: "asistente", label: "Conectar mi asistente", hint: "Claude y otros chats" },
  ],
  opositor: [
    { key: "practica", label: "Practicar test", hint: "Preguntas por itinerario" },
    { key: "temario", label: "Mi temario", hint: "Temas abiertos" },
    { key: "convocatoria", label: "Mis convocatorias", hint: "Fases, plazos y checklist" },
    { key: "asistente", label: "Conectar mi asistente", hint: "Tu tutor en el chat" },
  ],
};

function defaultNavFor(role: UserRole): NavKey {
  return NAV_BY_ROLE[role][0].key;
}

const SIDEBAR_STORAGE_KEY = "sidebar_open";

function initialSidebarOpen(): boolean {
  if (typeof window === "undefined") return true;
  if (window.innerWidth <= 860) return false;
  const saved = localStorage.getItem(SIDEBAR_STORAGE_KEY);
  return saved === null ? true : saved === "true";
}

export default function App() {
  const [err, setErr] = useState<string | null>(null);
  const [sidebarOpen, setSidebarOpen] = useState<boolean>(initialSidebarOpen);
  const [activeNav, setActiveNav] = useState<NavKey>("practica");
  const session = useSession(setErr);

  const currentRole = session.me?.role;
  useEffect(() => {
    if (!currentRole) return;
    setActiveNav(defaultNavFor(currentRole));
    if (window.innerWidth <= 860) setSidebarOpen(false);
    setErr(null);
  }, [currentRole]);

  const toggleSidebar = () => {
    setSidebarOpen((open) => {
      const next = !open;
      if (window.innerWidth > 860) {
        localStorage.setItem(SIDEBAR_STORAGE_KEY, String(next));
      }
      return next;
    });
  };

  if (!session.me || !session.token) {
    return (
      <main className="login-shell">
        <h1 className="app-title">Oposiciones</h1>
        <LoginCard
          email={session.email}
          password={session.password}
          registerConvocatoria={session.registerConvocatoria}
          err={err}
          onEmail={session.setEmail}
          onPassword={session.setPassword}
          onRegisterConvocatoria={session.setRegisterConvocatoria}
          onLogin={() => void session.login()}
          onRegister={() => void session.register()}
        />
      </main>
    );
  }

  const me = session.me;
  const token = session.token;
  const navItems = NAV_BY_ROLE[me.role];
  const validNav = navItems.some((item) => item.key === activeNav)
    ? activeNav
    : defaultNavFor(me.role);

  const selectNav = (key: NavKey) => {
    setErr(null);
    setActiveNav(key);
    if (window.innerWidth <= 860) setSidebarOpen(false);
  };

  return (
    <div className="app-layout">
      <Topbar
        me={me}
        switchingRole={session.switchingRole}
        sidebarOpen={sidebarOpen}
        onToggleSidebar={toggleSidebar}
        onSwitchRole={(role) => void session.switchRole(role)}
        onLogout={session.logout}
      />
      <div className="app-body">
        {sidebarOpen && (
          <div
            className="sidebar-backdrop"
            aria-hidden="true"
            onClick={() => setSidebarOpen(false)}
          />
        )}
        <aside
          className={
            sidebarOpen ? "app-sidebar app-sidebar-open" : "app-sidebar app-sidebar-collapsed"
          }
          aria-hidden={!sidebarOpen}
        >
          <nav className="sidebar-nav" aria-label="Navegación principal">
            {navItems.map((item) => (
              <button
                key={item.key}
                type="button"
                className={
                  item.key === validNav ? "sidebar-link sidebar-link-active" : "sidebar-link"
                }
                aria-current={item.key === validNav ? "page" : undefined}
                onClick={() => selectNav(item.key)}
              >
                <span className="sidebar-link-title">{item.label}</span>
                <span className="sidebar-link-hint">{item.hint}</span>
              </button>
            ))}
          </nav>
        </aside>

        <main className="app-main" key={`${me.role}-${validNav}`}>
          {err && (
            <div className="error-banner" role="alert">
              <span>{err}</span>
              <button type="button" className="btn-ghost" onClick={() => setErr(null)}>
                Cerrar
              </button>
            </div>
          )}

          {me.role === "administrador" && (
            <>
              {(validNav === "catalogo" ||
                validNav === "itinerarios" ||
                validNav === "activaciones" ||
                validNav === "estadisticas") && (
                <AdminPanel token={token} section={validNav} setErr={setErr} />
              )}
              {validNav === "convocatorias" && (
                <AdminConvocatoriasPanel token={token} setErr={setErr} />
              )}
              {validNav === "revision" && (
                <QuestionReviewPanel token={token} canCreate={false} setErr={setErr} />
              )}
              {validNav === "asistente" && (
                <AssistantConnectionPanel
                  token={token}
                  role={me.role}
                  accountRole={me.base_role}
                  setErr={setErr}
                />
              )}
            </>
          )}

          {me.role === "formador" && (
            <>
              {(validNav === "resumen" || validNav === "grupos" || validNav === "temario") && (
                <TrainerPanel token={token} section={validNav} setErr={setErr} />
              )}
              {validNav === "convocatorias" && (
                <AdminConvocatoriasPanel token={token} setErr={setErr} />
              )}
              {validNav === "revision" && (
                <QuestionReviewPanel token={token} canCreate={true} setErr={setErr} />
              )}
              {validNav === "asistente" && (
                <AssistantConnectionPanel
                  token={token}
                  role={me.role}
                  accountRole={me.base_role}
                  setErr={setErr}
                />
              )}
            </>
          )}

          {me.role === "opositor" && (
            <>
              {validNav === "practica" && <PracticePanel token={token} setErr={setErr} />}
              {validNav === "temario" && <VisibleSyllabusPanel token={token} setErr={setErr} />}
              {validNav === "convocatoria" && (
                <ConvocatoriaPanel
                  token={token}
                  me={me}
                  setErr={setErr}
                  refreshMe={session.refreshMe}
                />
              )}
              {validNav === "asistente" && (
                <AssistantConnectionPanel
                  token={token}
                  role={me.role}
                  accountRole={me.base_role}
                  setErr={setErr}
                />
              )}
            </>
          )}
        </main>
      </div>
    </div>
  );
}
