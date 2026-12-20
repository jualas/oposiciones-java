import { useState } from "react";
import { catchToMessage } from "../../../shared/api/errors";
import type { Question } from "../../../shared/api/types";
import { loadPracticeQuestions, submitAttempt } from "../data/practicaApi";

export function usePractice(token: string, setErr: (value: string | null) => void) {
  const [questions, setQuestions] = useState<Question[]>([]);
  const [pick, setPick] = useState<Record<number, number>>({});
  const [result, setResult] = useState<string | null>(null);

  const loadPractice = async () => {
    setErr(null);
    setResult(null);
    try {
      const q = await loadPracticeQuestions(token);
      setQuestions(q);
      setPick({});
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const submitOne = async (q: Question) => {
    setErr(null);
    const sel = pick[q.id];
    if (sel === undefined) {
      setErr("Selecciona una opción");
      return;
    }
    try {
      const a = await submitAttempt(token, q.id, sel);
      setResult(a.is_correct ? "Correcto" : "Incorrecto");
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  return { questions, pick, setPick, result, loadPractice, submitOne };
}
