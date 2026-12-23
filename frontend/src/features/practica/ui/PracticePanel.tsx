import { questionOrigin } from "../../../shared/questionOrigin";
import { topicLabel } from "../../../shared/topicLabel";
import { usePractice } from "../application/usePractice";

const OPTION_LETTERS = ["A", "B", "C", "D", "E", "F"];

export function PracticePanel({
  token,
  setErr,
}: {
  token: string;
  setErr: (value: string | null) => void;
}) {
  const p = usePractice(token, setErr);

  return (
    <section className="workspace-section practice-stage">
      <div className="section-header">
        <div>
          <h2>Practicar test</h2>
          <p className="muted">
            Resuelve preguntas del banco validado y comprueba tu acierto al instante.
          </p>
        </div>
        {p.answeredCount > 0 && (
          <span className="badge badge-success">
            Aciertos: {p.correctCount} / {p.answeredCount}
          </span>
        )}
      </div>

      <div className="card">
        <div className="form-row">
          {p.tracks.length > 0 && (
            <label>
              Oposición
              <select value={p.trackId} onChange={(e) => p.setTrackId(e.target.value)}>
                <option value="">Elige una oposición</option>
                {p.tracks.map((t) => (
                  <option key={t.id} value={t.id}>
                    {t.title}
                  </option>
                ))}
              </select>
            </label>
          )}
          {p.topics.length > 0 && (
            <label>
              Tema
              <select value={p.topicUid} onChange={(e) => p.setTopicUid(e.target.value)}>
                <option value="">Todos los temas</option>
                {p.topics.map((t) => (
                  <option key={t.uid} value={t.uid}>
                    {topicLabel(t)} ({t.practice_questions})
                  </option>
                ))}
              </select>
            </label>
          )}
          <label className="field-narrow">
            Preguntas
            <select value={p.limit} onChange={(e) => p.setLimit(Number(e.target.value))}>
              <option value={3}>3 preguntas</option>
              <option value={5}>5 preguntas</option>
              <option value={10}>10 preguntas</option>
              <option value={20}>20 preguntas</option>
            </select>
          </label>
          <div className="field-action">
            <button
              type="button"
              className="btn-primary"
              disabled={p.loading || !p.trackId}
              onClick={() => void p.loadPractice()}
            >
              {p.loading ? "Cargando..." : p.questions.length ? "Nueva tanda" : "Empezar práctica"}
            </button>
          </div>
        </div>
      </div>

      {p.questions.length === 0 && (
        <div className="card stack-md">
          <p className="empty-state">
            {p.tracksLoaded && p.tracks.length === 0
              ? "Todavía no estás en ningún grupo con oposición. Pide a tu formador que te añada para practicar."
              : p.trackId
                ? "Pulsa «Empezar práctica» para cargar una tanda de preguntas."
                : "Elige una oposición y pulsa «Empezar práctica»."}
          </p>
        </div>
      )}

      {p.questions.map((q, qIdx) => {
        const ans = p.answers[q.id];
        const origin = questionOrigin(q.source, q.exam_label);
        return (
          <article key={q.id} className="card stack-md practice-question">
            <div className="practice-q-head">
              <span className="badge badge-muted">
                Pregunta {qIdx + 1} de {p.questions.length}
              </span>
              {origin && <span className="badge badge-muted">{origin}</span>}
              {q.article_ref && <span className="mono muted">{q.article_ref}</span>}
            </div>
            <p className="practice-stem">{q.text}</p>
            <div className="practice-options">
              {q.options.map((o, i) => {
                const isSelected = p.pick[q.id] === i;
                const isCorrectOpt = ans && ans.correct_index === i;
                const isWrongPick = ans && isSelected && !ans.is_correct;
                const cls = isCorrectOpt
                  ? "option-card option-card-correct"
                  : isWrongPick
                    ? "option-card option-card-wrong"
                    : isSelected
                      ? "option-card option-card-selected"
                      : "option-card";
                return (
                  <label key={i} className={cls}>
                    <input
                      type="radio"
                      name={`q-${q.id}`}
                      checked={isSelected}
                      disabled={Boolean(ans)}
                      onChange={() => p.setPick((prev) => ({ ...prev, [q.id]: i }))}
                    />
                    <span>
                      <strong>{OPTION_LETTERS[i] ?? i + 1})</strong> {o}
                    </span>
                  </label>
                );
              })}
            </div>
            <div className="practice-q-foot">
              {!ans ? (
                <button
                  type="button"
                  className="btn-primary"
                  onClick={() => void p.submitOne(q)}
                >
                  Comprobar respuesta
                </button>
              ) : (
                <span className={`badge ${ans.is_correct ? "badge-success" : "badge-danger"}`}>
                  {ans.is_correct
                    ? "Correcto"
                    : `Incorrecto — respuesta correcta: ${OPTION_LETTERS[ans.correct_index] ?? ans.correct_index + 1}`}
                </span>
              )}
            </div>
          </article>
        );
      })}
    </section>
  );
}

