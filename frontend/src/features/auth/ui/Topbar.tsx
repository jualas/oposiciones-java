import type { User } from "../../../shared/api/types";
import { roleLabel } from "../domain/roles";

export function Topbar({ me, onLogout }: { me: User; onLogout: () => void }) {
  return (
    <div className="card topbar">
      <div>
        <p>
          <strong>{me.email}</strong>
          <span className="badge badge-role">{roleLabel[me.role] ?? me.role}</span>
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
      <button type="button" className="btn-ghost" onClick={onLogout}>
        Salir
      </button>
    </div>
  );
}
