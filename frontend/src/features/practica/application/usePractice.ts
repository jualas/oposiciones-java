import { useEffect, useState } from "react";
import { catchToMessage } from "../../../shared/api/errors";
import type { AttemptOut, ExamTrack, Question } from "../../../shared/api/types";
import { loadPracticeQuestions, loadPracticeTracks, submitAttempt } from "../data/practicaApi";

export function usePractice(token: string, setErr: (value: string | null) => void) {
  const [tracks, setTracks] = useState<ExamTrack[]>([]);
  const [trackId, setTrackId] = useState("");
  const [limit, setLimit] = useState(5);
  const [questions, setQuestions] = useState<Question[]>([]);
  const [pick, setPick] = useState<Record<number, number>>({});
  const [answers, setAnswers] = useState<Record<number, AttemptOut>>({});
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    void loadPracticeTracks(token)
      .then(setTracks)
      .catch(() => undefined);
  }, [token]);

  const loadPractice = async () => {
    setErr(null);
    setLoading(true);
    try {
      const q = await loadPracticeQuestions(token, limit, trackId ? Number(trackId) : undefined);
      setQuestions(q);
      setPick({});
      setAnswers({});
    } catch (e) {
      setErr(catchToMessage(e));
    } finally {
      setLoading(false);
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
      setAnswers((prev) => ({ ...prev, [q.id]: a }));
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  const answeredCount = Object.keys(answers).length;
  const correctCount = Object.values(answers).filter((a) => a.is_correct).length;

  return {
    tracks,
    trackId,
    setTrackId,
    limit,
    setLimit,
    questions,
    pick,
    setPick,
    answers,
    loading,
    answeredCount,
    correctCount,
    loadPractice,
    submitOne,
  };
}

