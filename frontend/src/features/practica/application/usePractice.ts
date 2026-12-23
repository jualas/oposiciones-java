import { useEffect, useState } from "react";
import { catchToMessage } from "../../../shared/api/errors";
import type { AttemptOut, ExamTrack, Question, TrackTopic } from "../../../shared/api/types";
import {
  loadPracticeQuestions,
  loadPracticeTopics,
  loadPracticeTracks,
  submitAttempt,
} from "../data/practicaApi";

export function usePractice(token: string, setErr: (value: string | null) => void) {
  const [tracks, setTracks] = useState<ExamTrack[]>([]);
  const [tracksLoaded, setTracksLoaded] = useState(false);
  const [trackId, setTrackId] = useState("");
  const [topics, setTopics] = useState<TrackTopic[]>([]);
  const [topicUid, setTopicUid] = useState("");
  const [limit, setLimit] = useState(5);
  const [questions, setQuestions] = useState<Question[]>([]);
  const [pick, setPick] = useState<Record<number, number>>({});
  const [answers, setAnswers] = useState<Record<number, AttemptOut>>({});
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    void loadPracticeTracks(token)
      .then((rows) => {
        setTracks(rows);
        setTracksLoaded(true);
        if (rows.length === 1) setTrackId(String(rows[0].id));
      })
      .catch((e) => setErr(catchToMessage(e)));
  }, [token, setErr]);

  // Al cambiar de oposición se empieza por todos sus temas. Solo se ofrecen los que tienen preguntas.
  useEffect(() => {
    setTopics([]);
    setTopicUid("");
    if (!trackId) return;
    let current = true;
    void loadPracticeTopics(token, Number(trackId))
      .then((rows) => {
        if (current) setTopics(rows.filter((row) => row.practice_questions > 0));
      })
      .catch((e) => {
        if (current) setErr(catchToMessage(e));
      });
    return () => {
      current = false;
    };
  }, [token, trackId, setErr]);

  const loadPractice = async () => {
    setErr(null);
    if (!trackId) {
      setErr("Elige una oposición para practicar");
      return;
    }
    setLoading(true);
    try {
      const q = await loadPracticeQuestions(token, limit, Number(trackId), topicUid || undefined);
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
    tracksLoaded,
    trackId,
    setTrackId,
    topics,
    topicUid,
    setTopicUid,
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

