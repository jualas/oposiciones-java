import { useQuestionReview } from "../application/useQuestionReview";

const OPTION_LETTERS = ["A", "B", "C", "D", "E", "F"];

export function QuestionReviewPanel({
  token,
  canCreate,
  setErr,
}: {
  token: string;
  canCreate: boolean;
  setErr: (value: string | null) => void;
}) {
  const r = useQuestionReview(token, setErr);
  const trackNameById = new Map(r.tracks.map((t) => [t.id, t.title]));

  return (
    <section className="workspace-section">
      <div className="section-header">
        <div>
          <h2>{canCreate ? "Banco y revisión de preguntas" : "Bandeja de revisión de preguntas"}</h2>
          <p className="muted">
            Las preguntas en estado <span className="mono">pending_review</span> no aparecen en
            práctica hasta que se aprueban.
          </p>
        </div>
        <div className="actions">
          {canCreate && (
            <button
              type="button"
              className="btn-primary"
              onClick={() => r.setShowCreate((prev) => !prev)}
            >
              {r.showCreate ? "Cerrar formulario" : "Nueva pregunta borrador"}
            </button>
          )}
          <button type="button" className="btn-secondary" onClick={() => void r.load()}>
            Actualizar
          </button>
        </div>
      </div>

      {canCreate && r.showCreate && (
        <div className="card stack-md">
          <h3>Crear pregunta borrador (entra en revisión)</h3>
          <label>
            Enunciado
            <textarea
              value={r.draftText}
              onChange={(e) => r.setDraftText(e.target.value)}
              placeholder="Redacta el enunciado de la pregunta..."
              rows={3}
            />
          </label>
          <div className="options-edit-grid">
            {r.draftOptions.map((opt, idx) => (
              <label key={idx}>
                Opción {OPTION_LETTERS[idx]}
                <input
                  value={opt}
                  onChange={(e) => r.setOptionAt(idx, e.target.value)}
                  placeholder={`Texto opción ${OPTION_LETTERS[idx]}`}
                />
              </label>
            ))}
          </div>
          <div className="form-row">
            <label className="field-narrow">
              Respuesta correcta
              <select
                value={r.draftCorrect}
                onChange={(e) => r.setDraftCorrect(Number(e.target.value))}
              >
                {r.draftOptions.map((_, idx) => (
                  <option key={idx} value={idx}>
                    Opción {OPTION_LETTERS[idx]}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Referencia normativa / artículo
              <input
                value={r.draftArticle}
                onChange={(e) => r.setDraftArticle(e.target.value)}
                placeholder="p. ej. Art. 14 CE"
              />
            </label>
            <label>
              Itinerario
              <select value={r.draftTrackId} onChange={(e) => r.setDraftTrackId(e.target.value)}>
                <option value="">Sin asignar</option>
                {r.tracks.map((t) => (
                  <option key={t.id} value={t.id}>
                    {t.title}
                  </option>
                ))}
              </select>
            </label>
          </div>
          <div className="actions stack-md">
            <button type="button" className="btn-primary" onClick={() => void r.submitDraft()}>
              Guardar en cola de revisión
            </button>
          </div>
        </div>
      )}

      <div className="card">
        <div className="toolbar-filters">
          <div className="segmented" role="group" aria-label="Filtrar estado de revisión">
            <button
              type="button"
              className={r.filter === "pending" ? "seg-btn seg-btn-active" : "seg-btn"}
              onClick={() => r.setFilter("pending")}
            >
              Pendientes
            </button>
            <button
              type="button"
              className={r.filter === "approved" ? "seg-btn seg-btn-active" : "seg-btn"}
              onClick={() => r.setFilter("approved")}
            >
              Aprobadas
            </button>
            <button
              type="button"
              className={r.filter === "all" ? "seg-btn seg-btn-active" : "seg-btn"}
              onClick={() => r.setFilter("all")}
            >
              Todas
            </button>
          </div>

          <label className="inline-filter">
            Itinerario
            <select value={r.trackFilter} onChange={(e) => r.setTrackFilter(e.target.value)}>
              <option value="">Todos</option>
              {r.tracks.map((t) => (
                <option key={t.id} value={t.id}>
                  {t.title}
                </option>
              ))}
            </select>
          </label>
        </div>

        {r.loading && !r.questions && <p className="muted stack-md">Cargando preguntas...</p>}
        {r.questions && r.questions.length === 0 && (
          <p className="empty-state">No hay preguntas en esta vista con el filtro seleccionado.</p>
        )}

        {r.questions && r.questions.length > 0 && (
          <div className="review-list stack-md">
            {r.questions.map((q) => (
              <article key={q.id} className="review-item">
                <div className="review-item-head">
                  <div className="actions">
                    <span className="mono muted">#{q.id}</span>
                    <span
                      className={`badge ${q.pending_review ? "badge-warn" : "badge-success"}`}
                    >
                      {q.pending_review ? "Pendiente de revisión" : "Aprobada"}
                    </span>
                    <span className="badge badge-muted">{q.source}</span>
                    {q.article_ref && <span className="mono muted">{q.article_ref}</span>}
                    {q.track_id && trackNameById.get(q.track_id) && (
                      <span className="muted">· {trackNameById.get(q.track_id)}</span>
                    )}
                  </div>
                  <button
                    type="button"
                    className={q.pending_review ? "btn-primary" : "btn-ghost"}
                    disabled={r.busyId === q.id}
                    onClick={() => void r.toggleReview(q, !q.pending_review)}
                  >
                    {q.pending_review ? "Aprobar para práctica" : "Devolver a revisión"}
                  </button>
                </div>
                <p className="review-stem">{q.text}</p>
                <ol className="review-options">
                  {q.options.map((opt, idx) => (
                    <li
                      key={idx}
                      className={idx === q.correct_index ? "review-opt review-opt-correct" : "review-opt"}
                    >
                      <strong>{OPTION_LETTERS[idx] ?? idx + 1})</strong> {opt}
                      {idx === q.correct_index && <span className="badge badge-success">Correcta</span>}
                    </li>
                  ))}
                </ol>
              </article>
            ))}
          </div>
        )}
      </div>
    </section>
  );
}
