import type { QuestionSource, ReviewStatus } from "../../../shared/api/types";
import { questionOrigin } from "../../../shared/questionOrigin";
import { topicLabel } from "../../../shared/topicLabel";
import { useQuestionReview } from "../application/useQuestionReview";

const OPTION_LETTERS = ["A", "B", "C", "D", "E", "F"];

const STATUS_TABS: { value: ReviewStatus; label: string }[] = [
  { value: "pending", label: "Pendientes" },
  { value: "approved", label: "Aprobadas" },
  { value: "discarded", label: "Descartadas" },
  { value: "all", label: "Todas" },
];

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
  const goToPage = (page: number) => {
    r.setPage(page);
    window.scrollTo({ top: 0 });
  };
  const trackNameById = new Map(r.tracks.map((t) => [t.id, t.title]));

  return (
    <section className="workspace-section">
      <div className="section-header">
        <div>
          <h2>{canCreate ? "Banco y revisión de preguntas" : "Bandeja de revisión de preguntas"}</h2>
          <p className="muted">
            Las preguntas pendientes no aparecen en práctica hasta que se aprueban. Las descartadas
            no aparecen nunca.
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
            {STATUS_TABS.map((tab) => (
              <button
                key={tab.value}
                type="button"
                aria-pressed={r.filter === tab.value}
                className={r.filter === tab.value ? "seg-btn seg-btn-active" : "seg-btn"}
                onClick={() => r.setFilter(tab.value)}
              >
                {tab.label}
              </button>
            ))}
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
          <label className="inline-filter">
            Procedencia
            <select
              value={r.sourceFilter}
              onChange={(e) => r.setSourceFilter(e.target.value as QuestionSource | "")}
            >
              <option value="">Todas</option>
              <option value="official">Examen oficial</option>
              <option value="generated">Generadas con IA</option>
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
                      className={`badge ${q.discarded ? "badge-danger" : q.pending_review ? "badge-warn" : "badge-success"}`}
                    >
                      {q.discarded
                        ? "Descartada"
                        : q.pending_review
                          ? "Pendiente de revisión"
                          : "Aprobada"}
                    </span>
                    <span className="badge badge-muted">
                      {questionOrigin(q.source, q.exam_label) ?? q.source}
                    </span>
                    {q.article_ref && <span className="mono muted">{q.article_ref}</span>}
                    {q.track_id && trackNameById.get(q.track_id) && (
                      <span className="muted">· {trackNameById.get(q.track_id)}</span>
                    )}
                  </div>
                  <div className="actions">
                    {q.pending_review && !q.discarded ? (
                      <>
                        <button
                          type="button"
                          className="btn-ghost"
                          disabled={r.busyId === q.id}
                          onClick={() => void r.review(q, true, true)}
                        >
                          Descartar
                        </button>
                        <button
                          type="button"
                          className="btn-primary"
                          disabled={r.busyId === q.id}
                          onClick={() => void r.review(q, false)}
                        >
                          Aprobar para práctica
                        </button>
                      </>
                    ) : (
                      <button
                        type="button"
                        className="btn-ghost"
                        disabled={r.busyId === q.id}
                        onClick={() => void r.review(q, true)}
                      >
                        Devolver a revisión
                      </button>
                    )}
                  </div>
                </div>
                {q.review_note && <p className="review-note">{q.review_note}</p>}
                {q.track_id !== null && (
                  <div className="muted review-topic">
                    {r.topicEditId === q.id ? (
                      <>
                        <label className="inline-filter">
                          Tema
                          <select
                            value={q.syllabus_uid ?? ""}
                            disabled={r.busyId === q.id}
                            onChange={(e) => void r.changeTopic(q, e.target.value)}
                          >
                            <option value="">Sin tema</option>
                            {(r.topicsByTrack[q.track_id] ?? []).map((t) => (
                              <option key={t.uid} value={t.uid}>
                                {topicLabel(t)}
                              </option>
                            ))}
                          </select>
                        </label>
                        <button type="button" className="btn-ghost" onClick={r.closeTopicEdit}>
                          Cancelar
                        </button>
                      </>
                    ) : (
                      <>
                        <span>{q.syllabus_title ? `Tema: ${q.syllabus_title}` : "Sin tema"}</span>
                        <button
                          type="button"
                          className="btn-ghost"
                          disabled={r.busyId === q.id}
                          onClick={() => void r.editTopic(q)}
                        >
                          {q.syllabus_title ? "Cambiar tema" : "Poner tema"}
                        </button>
                      </>
                    )}
                  </div>
                )}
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
                {(q.source_quote || q.explanation || q.source_url) && (
                  <div className="review-evidence">
                    {q.explanation && <p>{q.explanation}</p>}
                    {q.source_quote && <blockquote>{q.source_quote}</blockquote>}
                    {q.source_url && (
                      <a href={q.source_url} target="_blank" rel="noopener noreferrer">
                        Abrir la fuente
                      </a>
                    )}
                  </div>
                )}
              </article>
            ))}
          </div>
        )}

        {r.total > 0 && (
          <nav className="review-pager" aria-label="Páginas de preguntas">
            <button
              type="button"
              className="btn-secondary"
              disabled={r.loading || r.page === 0}
              onClick={() => goToPage(r.page - 1)}
            >
              Anterior
            </button>
            <span className="muted">
              Página {r.page + 1} de {r.pageCount} · {r.total} preguntas
            </span>
            <button
              type="button"
              className="btn-secondary"
              disabled={r.loading || r.page + 1 >= r.pageCount}
              onClick={() => goToPage(r.page + 1)}
            >
              Siguiente
            </button>
          </nav>
        )}
      </div>
    </section>
  );
}
