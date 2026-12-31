import { useState } from "react";
import type { OpositorConvocatoriaStage, User } from "../../../shared/api/types";
import {
  DEFAULT_CHECKLIST_ITEMS,
  MILESTONE_KIND_LABELS,
  PHASE_LABELS,
  PHASE_ORDER,
  STAGE_LABELS,
  STAGE_ORDER,
  TURN_LABELS,
  calculateExamScore,
  formatCountdown,
  formatDateRange,
  phaseProgressIndex,
  stageBadgeClass,
} from "../../../shared/convocatoriaMeta";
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
  const c = useConvocatoria(token, me, setErr, refreshMe);
  const selected = c.selected;
  const activePhaseIdx = selected ? phaseProgressIndex(selected.convocatoria.phase) : 0;

  // Calculadora de nota post-examen (estado local)
  const [calcTotal, setCalcTotal] = useState("100");
  const [calcCorrect, setCalcCorrect] = useState("65");
  const [calcWrong, setCalcWrong] = useState("15");
  const [calcMaxScore, setCalcMaxScore] = useState("50");
  const [calcPenalty, setCalcPenalty] = useState("0.3333333");
  const [calcCutoff, setCalcCutoff] = useState("");
  const scoreResult = calculateExamScore({
    totalQuestions: Number(calcTotal) || 100,
    correct: Number(calcCorrect) || 0,
    wrong: Number(calcWrong) || 0,
    maxScore: Number(calcMaxScore) || 50,
    penaltyRatio: Number(calcPenalty) || 0,
    cutoffScore: calcCutoff.trim() === "" ? null : Number(calcCutoff),
  });

  // Combinar tareas predefinidas + tareas personalizadas del usuario
  const defaultKeys = new Set(DEFAULT_CHECKLIST_ITEMS.map((item) => item.key));
  const customChecklistKeys = Object.keys(c.checklistInput).filter((k) => !defaultKeys.has(k));

  return (
    <section className="workspace-section">
      <div className="section-header">
        <div>
          <h2>Mis convocatorias</h2>
          <p className="muted">
            Sigue una o varias convocatorias en paralelo, controla tus plazos críticos y lleva tu
            checklist personal. La convocatoria marcada como principal se usa como objetivo en tus
            prácticas.
          </p>
        </div>
        <button type="button" className="btn-secondary" onClick={() => void c.loadAll()}>
          Actualizar
        </button>
      </div>

      {c.urgentDeadlines.length > 0 && (
        <div className="deadline-alerts card" role="region" aria-label="Recordatorios de plazos críticos">
          <h3>Recordatorios de plazos críticos (próximos 14 días)</h3>
          <ul className="deadline-alert-list">
            {c.urgentDeadlines.map((alert) => (
              <li key={`${alert.trackingId}-${alert.milestoneId}`}>
                <button
                  type="button"
                  className="btn-link"
                  onClick={() => c.setSelectedId(alert.trackingId)}
                >
                  {alert.convocatoriaTitle}
                </button>
                <span>
                  {" · "}
                  <strong>{alert.milestoneTitle}</strong> ({formatDateRange(alert.deadlineIso, null)})
                </span>
                <span className="badge badge-warn">{alert.countdownLabel}</span>
              </li>
            ))}
          </ul>
        </div>
      )}

      <div className="card">
        <h3>Seguir una convocatoria oficial</h3>
        {c.availableToAdd.length === 0 ? (
          <p className="muted">
            {c.catalog.length === 0
              ? "Todavía no hay convocatorias oficiales publicadas en el catálogo. Puedes indicar tu identificador manualmente al final de esta pantalla."
              : "Ya estás siguiendo todas las convocatorias publicadas disponibles."}
          </p>
        ) : (
          <div className="form-row">
            <label>
              Convocatoria disponible
              <select
                value={c.addConvocatoriaId}
                onChange={(e) => c.setAddConvocatoriaId(e.target.value)}
              >
                {c.availableToAdd.map((item) => (
                  <option key={item.id} value={item.id}>
                    {item.title} ({item.year} · {TURN_LABELS[item.turn]}
                    {item.seats !== null && item.seats !== undefined ? ` · ${item.seats} plazas` : ""})
                  </option>
                ))}
              </select>
            </label>
            <div className="field-action">
              <button
                type="button"
                className="btn-primary"
                disabled={c.saving || !c.addConvocatoriaId}
                onClick={() => void c.addSelectedFromCatalog()}
              >
                Seguir convocatoria
              </button>
            </div>
          </div>
        )}
      </div>

      {c.tracked.length === 0 && !c.loading && (
        <div className="card stack-md">
          <p className="empty-state">
            Aún no sigues ninguna convocatoria del catálogo. Añade una arriba para ver su línea de
            tiempo, plazos críticos y checklist personal.
          </p>
        </div>
      )}

      {c.tracked.length > 0 && (
        <div className="master-detail stack-md">
          <div className="card master-pane">
            <h3>Convocatorias en seguimiento ({c.tracked.length})</h3>
            <div className="conv-list">
              {c.tracked.map((item) => {
                const countdown = formatCountdown(item.convocatoria.next_critical_milestone);
                const isSelected = selected?.id === item.id;
                return (
                  <button
                    key={item.id}
                    type="button"
                    className={isSelected ? "conv-card conv-card-active" : "conv-card"}
                    onClick={() => c.setSelectedId(item.id)}
                  >
                    <div className="conv-card-head">
                      <strong>{item.convocatoria.title}</strong>
                      {item.is_primary && <span className="badge badge-success">Principal</span>}
                    </div>
                    <div className="muted mono">{item.convocatoria.code}</div>
                    <div className="conv-card-meta">
                      <span className={`badge ${stageBadgeClass(item.stage)}`}>
                        {STAGE_LABELS[item.stage]}
                      </span>
                      <span className="badge badge-muted">
                        {PHASE_LABELS[item.convocatoria.phase]}
                      </span>
                      {countdown && <span className="badge badge-warn">{countdown}</span>}
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          {selected && (
            <div className="detail-pane">
              <div className="card">
                <div className="section-header">
                  <div>
                    <h3>{selected.convocatoria.title}</h3>
                    <p className="muted">
                      {selected.convocatoria.track_title} · {selected.convocatoria.year} ·{" "}
                      {TURN_LABELS[selected.convocatoria.turn]}
                      {selected.convocatoria.seats !== null &&
                      selected.convocatoria.seats !== undefined
                        ? ` · ${selected.convocatoria.seats} plazas`
                        : ""}
                    </p>
                  </div>
                  <div className="conv-actions">
                    {!selected.is_primary && (
                      <button
                        type="button"
                        className="btn-secondary"
                        disabled={c.saving}
                        onClick={() => void c.makePrimary(selected.id)}
                      >
                        Marcar como principal
                      </button>
                    )}
                    <button
                      type="button"
                      className="btn-ghost"
                      disabled={c.saving}
                      onClick={() => void c.removeTracking(selected.id)}
                    >
                      Dejar de seguir
                    </button>
                  </div>
                </div>

                {(selected.convocatoria.boe_url ||
                  selected.convocatoria.portal_url ||
                  selected.convocatoria.milestones.length > 0) && (
                  <div className="conv-links">
                    {selected.convocatoria.boe_url && (
                      <a
                        href={selected.convocatoria.boe_url}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="btn-link"
                      >
                        Ver en BOE{selected.convocatoria.boe_id ? ` (${selected.convocatoria.boe_id})` : ""} ↗
                      </a>
                    )}
                    {selected.convocatoria.portal_url && (
                      <a
                        href={selected.convocatoria.portal_url}
                        target="_blank"
                        rel="noopener noreferrer"
                        className="btn-link"
                      >
                        Sede electrónica / seguimiento ↗
                      </a>
                    )}
                    {selected.convocatoria.milestones.length > 0 && (
                      <button
                        type="button"
                        className="btn-ghost"
                        onClick={c.downloadSelectedIcs}
                      >
                        Exportar hitos (.ics)
                      </button>
                    )}
                  </div>
                )}

                {c.syllabusDiff && c.syllabusDiff.has_changes && (
                  <div className="diff-banner stack-md">
                    <strong>
                      Cambios de temario detectados ({c.syllabusDiff.from_version} →{" "}
                      {c.syllabusDiff.to_version}):
                    </strong>{" "}
                    <span>
                      +{c.syllabusDiff.added.length} nuevos · ~{c.syllabusDiff.modified.length}{" "}
                      modificados · -{c.syllabusDiff.removed.length} suprimidos
                    </span>
                    <ul className="diff-list">
                      {c.syllabusDiff.added.map((t) => (
                        <li key={`add-${t.uid}`}>
                          <span className="badge badge-success">Nuevo</span> {t.title}
                        </li>
                      ))}
                      {c.syllabusDiff.modified.map((t) => (
                        <li key={`mod-${t.uid}`}>
                          <span className="badge badge-warn">Modificado</span> {t.title}
                          {t.previous_title ? ` (antes: ${t.previous_title})` : ""}
                        </li>
                      ))}
                      {c.syllabusDiff.removed.map((t) => (
                        <li key={`rem-${t.uid}`}>
                          <span className="badge badge-danger">Suprimido</span> {t.title}
                        </li>
                      ))}
                    </ul>
                  </div>
                )}

                {selected.convocatoria.next_critical_milestone && (
                  <div className="deadline-banner stack-md">
                    <div>
                      <strong>Próximo plazo crítico:</strong>{" "}
                      {selected.convocatoria.next_critical_milestone.title} (
                      {formatDateRange(
                        selected.convocatoria.next_critical_milestone.starts_at,
                        selected.convocatoria.next_critical_milestone.ends_at,
                      )}
                      )
                    </div>
                    <span className="badge badge-warn">
                      {formatCountdown(selected.convocatoria.next_critical_milestone)}
                    </span>
                  </div>
                )}

                <div className="stack-md">
                  <h4>Línea de tiempo oficial</h4>
                  <ol className="phase-stepper" aria-label="Fases de la convocatoria">
                    {PHASE_ORDER.map((phase, idx) => {
                      const stateClass =
                        idx < activePhaseIdx
                          ? "phase-step phase-step-done"
                          : idx === activePhaseIdx
                            ? "phase-step phase-step-current"
                            : "phase-step";
                      return (
                        <li key={phase} className={stateClass}>
                          <span className="phase-dot" aria-hidden="true" />
                          <span>{PHASE_LABELS[phase]}</span>
                        </li>
                      );
                    })}
                  </ol>
                </div>

                <div className="stack-md">
                  <h4>Calendario de hitos</h4>
                  {selected.convocatoria.milestones.length === 0 ? (
                    <p className="muted">Sin hitos publicados todavía para esta convocatoria.</p>
                  ) : (
                    <div className="table-wrap">
                      <table className="data-table">
                        <thead>
                          <tr>
                            <th>Hito</th>
                            <th>Fechas</th>
                            <th>Plazo</th>
                            <th>Enlace</th>
                          </tr>
                        </thead>
                        <tbody>
                          {selected.convocatoria.milestones.map((ms) => {
                            const cd = formatCountdown(ms);
                            return (
                              <tr key={ms.id}>
                                <td>
                                  <strong>{ms.title}</strong>
                                  <div className="muted">{MILESTONE_KIND_LABELS[ms.kind]}</div>
                                  {ms.notes && <div className="muted">{ms.notes}</div>}
                                </td>
                                <td className="mono">
                                  {formatDateRange(ms.starts_at, ms.ends_at)}
                                </td>
                                <td>
                                  {ms.is_critical ? (
                                    <span className="badge badge-warn">
                                      Crítico{cd ? ` · ${cd}` : ""}
                                    </span>
                                  ) : (
                                    <span className="badge badge-muted">{cd ?? "Informativo"}</span>
                                  )}
                                </td>
                                <td>
                                  {ms.official_url ? (
                                    <a
                                      href={ms.official_url}
                                      target="_blank"
                                      rel="noopener noreferrer"
                                    >
                                      Resolución ↗
                                    </a>
                                  ) : (
                                    <span className="muted">—</span>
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
              </div>

              <div className="card stack-md">
                <h3>Mi estado y seguimiento privado</h3>
                <p className="muted">
                  Tu formador puede consultar únicamente tu <strong>estado administrativo</strong>{" "}
                  para orientar al grupo. Tu justificante, checklist y notas personales son
                  estrictamente privados.
                </p>

                <div className="form-row stack-md">
                  <label>
                    Estado administrativo
                    <select
                      value={c.stageInput}
                      onChange={(e) =>
                        c.setStageInput(e.target.value as OpositorConvocatoriaStage)
                      }
                    >
                      {STAGE_ORDER.map((st) => (
                        <option key={st} value={st}>
                          {STAGE_LABELS[st]}
                        </option>
                      ))}
                    </select>
                  </label>
                  <label>
                    Nº de registro / justificante (privado)
                    <input
                      value={c.registrationRefInput}
                      onChange={(e) => c.setRegistrationRefInput(e.target.value)}
                      placeholder="p. ej. REGAGE26e00012345"
                      maxLength={120}
                      className="mono"
                    />
                  </label>
                </div>

                <div className="stack-md">
                  <h4>Checklist personal</h4>
                  <div className="checklist-grid">
                    {DEFAULT_CHECKLIST_ITEMS.map((item) => (
                      <label key={item.key} className="checklist-item">
                        <input
                          type="checkbox"
                          checked={Boolean(c.checklistInput[item.key])}
                          onChange={() => void c.toggleChecklistKey(item.key)}
                        />
                        <span>{item.label}</span>
                      </label>
                    ))}
                    {customChecklistKeys.map((key) => (
                      <label key={key} className="checklist-item">
                        <input
                          type="checkbox"
                          checked={Boolean(c.checklistInput[key])}
                          onChange={() => void c.toggleChecklistKey(key)}
                        />
                        <span>{key}</span>
                      </label>
                    ))}
                  </div>
                  <div className="form-row stack-md">
                    <label>
                      Añadir tarea propia al checklist
                      <input
                        value={c.newTaskLabel}
                        onChange={(e) => c.setNewTaskLabel(e.target.value)}
                        placeholder="p. ej. Compulsar certificado de idiomas"
                        maxLength={80}
                      />
                    </label>
                    <div className="field-action">
                      <button
                        type="button"
                        className="btn-secondary"
                        disabled={!c.newTaskLabel.trim()}
                        onClick={() => void c.addCustomChecklistItem()}
                      >
                        Añadir tarea
                      </button>
                    </div>
                  </div>
                </div>

                <label className="stack-md">
                  Notas privadas
                  <textarea
                    value={c.notesInput}
                    onChange={(e) => c.setNotesInput(e.target.value)}
                    placeholder="Aula asignada, recordatorios de documentación, estrategia de examen..."
                    rows={4}
                    maxLength={4000}
                  />
                </label>

                <div className="form-row stack-md">
                  <button
                    type="button"
                    className="btn-primary"
                    disabled={c.saving}
                    onClick={() => void c.saveTrackingDetails()}
                  >
                    Guardar seguimiento
                  </button>
                  {c.savedMsg && <span className="result-box">{c.savedMsg}</span>}
                </div>
              </div>

              <details className="card stack-md">
                <summary className="conv-summary-toggle">
                  Calculadora de nota post-examen (baremo y penalización)
                </summary>
                <div className="stack-md">
                  <div className="form-row">
                    <label className="field-narrow">
                      Preguntas
                      <input
                        type="number"
                        min={1}
                        value={calcTotal}
                        onChange={(e) => setCalcTotal(e.target.value)}
                      />
                    </label>
                    <label className="field-narrow">
                      Aciertos
                      <input
                        type="number"
                        min={0}
                        value={calcCorrect}
                        onChange={(e) => setCalcCorrect(e.target.value)}
                      />
                    </label>
                    <label className="field-narrow">
                      Fallos
                      <input
                        type="number"
                        min={0}
                        value={calcWrong}
                        onChange={(e) => setCalcWrong(e.target.value)}
                      />
                    </label>
                    <label className="field-narrow">
                      Nota máxima
                      <input
                        type="number"
                        min={1}
                        step="0.5"
                        value={calcMaxScore}
                        onChange={(e) => setCalcMaxScore(e.target.value)}
                      />
                    </label>
                  </div>
                  <div className="form-row stack-md">
                    <label>
                      Penalización por fallo
                      <select
                        value={calcPenalty}
                        onChange={(e) => setCalcPenalty(e.target.value)}
                      >
                        <option value="0.3333333">1/3 (AGE / TAI estándar)</option>
                        <option value="0.25">1/4 (cada 4 fallos resta 1)</option>
                        <option value="0.5">1/2 (cada 2 fallos resta 1)</option>
                        <option value="0">Sin penalización</option>
                      </select>
                    </label>
                    <label className="field-narrow">
                      Nota de corte (opcional)
                      <input
                        type="number"
                        min={0}
                        step="0.01"
                        placeholder="p. ej. 26.5"
                        value={calcCutoff}
                        onChange={(e) => setCalcCutoff(e.target.value)}
                      />
                    </label>
                  </div>
                  <div className="score-summary stack-md">
                    <div>
                      <span className="muted">En blanco:</span> <strong>{scoreResult.blank}</strong>
                    </div>
                    <div>
                      <span className="muted">Aciertos netos:</span>{" "}
                      <strong>{scoreResult.netHits}</strong>
                    </div>
                    <div>
                      <span className="muted">Nota estimada:</span>{" "}
                      <strong>
                        {scoreResult.score} / {Number(calcMaxScore) || 50}
                      </strong>{" "}
                      <span className="muted">({scoreResult.percentage}%)</span>
                    </div>
                    {scoreResult.passedCutoff !== null && (
                      <span
                        className={`badge ${
                          scoreResult.passedCutoff ? "badge-success" : "badge-danger"
                        }`}
                      >
                        {scoreResult.passedCutoff
                          ? `Supera corte (+${scoreResult.marginFromCutoff})`
                          : `Bajo corte (${scoreResult.marginFromCutoff})`}
                      </span>
                    )}
                  </div>
                </div>
              </details>
            </div>
          )}
        </div>
      )}

      <details className="card stack-md">
        <summary className="conv-summary-toggle">
          Identificador manual e historial de cambios ({c.convocatoriaHistory?.length ?? 0})
        </summary>
        <div className="stack-md">
          <div className="form-row">
            <label>
              Código de convocatoria actual
              <input
                value={c.convocatoriaInput}
                onChange={(e) => c.setConvocatoriaInput(e.target.value)}
                placeholder="p. ej. TAI-IL_2026"
                className="mono"
              />
            </label>
            <div className="field-action">
              <button
                type="button"
                className="btn-secondary"
                onClick={() => void c.saveMyConvocatoria()}
              >
                Guardar código manual
              </button>
            </div>
          </div>
          {me.convocatoria_set_at && (
            <p className="muted">
              Última actualización: {new Date(me.convocatoria_set_at).toLocaleString()}
            </p>
          )}
          {c.convocatoriaHistory && c.convocatoriaHistory.length > 0 && (
            <div className="table-wrap stack-md">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Fecha</th>
                    <th>Origen</th>
                    <th>Cambio</th>
                  </tr>
                </thead>
                <tbody>
                  {c.convocatoriaHistory.map((ev) => (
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
        </div>
      </details>
    </section>
  );
}
