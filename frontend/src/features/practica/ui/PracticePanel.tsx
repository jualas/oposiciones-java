import { usePractice } from "../application/usePractice";

export function PracticePanel({
  token,
  setErr,
}: {
  token: string;
  setErr: (value: string | null) => void;
}) {
  const { questions, pick, setPick, result, loadPractice, submitOne } = usePractice(token, setErr);
  return (
    <div className="card">
      <h2>Práctica (Constitución)</h2>
      <p className="muted">Resuelve preguntas y valida tu progreso por intento.</p>
      <button type="button" className="btn-primary" onClick={() => void loadPractice()}>
        Cargar 3 preguntas
      </button>
      {questions.length === 0 && (
        <p className="empty-state">Aún no hay preguntas cargadas en esta sesión.</p>
      )}
      {questions.map((q) => (
        <div key={q.id} className="stack-md">
          <p>{q.text}</p>
          {q.options.map((o, i) => (
            <label key={i} className="option-row">
              <input
                type="radio"
                name={`q-${q.id}`}
                checked={pick[q.id] === i}
                onChange={() => setPick({ ...pick, [q.id]: i })}
              />
              {o}
            </label>
          ))}
          <button type="button" onClick={() => void submitOne(q)}>
            Enviar respuesta
          </button>
        </div>
      ))}
      {result && <p className="result-box">{result}</p>}
    </div>
  );
}
