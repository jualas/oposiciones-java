import { useState } from "react";
import { AdminPanel } from "../features/administracion";
import { LoginCard, Topbar, useSession } from "../features/auth";
import { ConvocatoriaPanel } from "../features/convocatoria";
import { TrainerPanel } from "../features/formador";
import { PracticePanel } from "../features/practica";
import { VisibleSyllabusPanel } from "../features/temario";

export default function App() {
  const [err, setErr] = useState<string | null>(null);
  const session = useSession(setErr);

  return (
    <main className="app-shell">
      <h1 className="app-title">Oposiciones (MVP)</h1>
      {!session.me || !session.token ? (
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
      ) : (
        <>
          <Topbar
            me={session.me}
            switchingRole={session.switchingRole}
            onSwitchRole={(role) => void session.switchRole(role)}
            onLogout={session.logout}
          />
          <div className="dashboard-grid" key={session.me.role}>
            <PracticePanel token={session.token} setErr={setErr} />
            {session.me.role === "opositor" && (
              <>
                <ConvocatoriaPanel
                  token={session.token}
                  me={session.me}
                  setErr={setErr}
                  refreshMe={session.refreshMe}
                />
                <VisibleSyllabusPanel token={session.token} setErr={setErr} />
              </>
            )}
            {session.me.role === "formador" && (
              <TrainerPanel token={session.token} setErr={setErr} />
            )}
            {session.me.role === "administrador" && (
              <AdminPanel token={session.token} setErr={setErr} />
            )}
          </div>
          {err && <p className="error">{err}</p>}
        </>
      )}
    </main>
  );
}
