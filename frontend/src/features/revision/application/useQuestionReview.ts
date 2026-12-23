import { useCallback, useEffect, useState } from "react";
import { catchToMessage } from "../../../shared/api/errors";
import type { ExamTrack, QuestionOut } from "../../../shared/api/types";
import {
  createDraftQuestion,
  listQuestions,
  listReviewTracks,
  reviewQuestion,
} from "../data/reviewApi";

export type ReviewFilter = "pending" | "approved" | "all";

export function useQuestionReview(token: string, setErr: (value: string | null) => void) {
  const [filter, setFilter] = useState<ReviewFilter>("pending");
  const [trackFilter, setTrackFilter] = useState("");
  const [tracks, setTracks] = useState<ExamTrack[]>([]);
  const [questions, setQuestions] = useState<QuestionOut[] | null>(null);
  const [loading, setLoading] = useState(false);
  const [busyId, setBusyId] = useState<number | null>(null);

  // Formulario alta borrador (solo modo formador)
  const [showCreate, setShowCreate] = useState(false);
  const [draftText, setDraftText] = useState("");
  const [draftOptions, setDraftOptions] = useState(["", "", "", ""]);
  const [draftCorrect, setDraftCorrect] = useState(0);
  const [draftArticle, setDraftArticle] = useState("");
  const [draftTrackId, setDraftTrackId] = useState("");

  useEffect(() => {
    void listReviewTracks(token)
      .then(setTracks)
      .catch(() => undefined);
  }, [token]);

  const load = useCallback(async () => {
    setErr(null);
    setLoading(true);
    try {
      const pendingReview =
        filter === "pending" ? true : filter === "approved" ? false : undefined;
      const trackId = trackFilter ? Number(trackFilter) : undefined;
      setQuestions(await listQuestions(token, { pendingReview, trackId }));
    } catch (e) {
      setErr(catchToMessage(e));
    } finally {
      setLoading(false);
    }
  }, [token, filter, trackFilter, setErr]);

  useEffect(() => {
    void load();
  }, [load]);

  const toggleReview = async (question: QuestionOut, nextPending: boolean) => {
    setErr(null);
    setBusyId(question.id);
    try {
      await reviewQuestion(token, question.id, nextPending);
      await load();
    } catch (e) {
      setErr(catchToMessage(e));
    } finally {
      setBusyId(null);
    }
  };

  const setOptionAt = (idx: number, val: string) => {
    setDraftOptions((prev) => prev.map((item, i) => (i === idx ? val : item)));
  };

  const submitDraft = async () => {
    const cleanText = draftText.trim();
    const cleanOpts = draftOptions.map((o) => o.trim()).filter(Boolean);
    if (!cleanText || cleanOpts.length < 2) {
      setErr("Introduce enunciado y al menos dos opciones");
      return;
    }
    if (draftCorrect >= cleanOpts.length) {
      setErr("La respuesta correcta seleccionada está fuera de rango");
      return;
    }
    setErr(null);
    try {
      await createDraftQuestion(token, {
        text: cleanText,
        options: cleanOpts,
        correct_index: draftCorrect,
        article_ref: draftArticle.trim() || null,
        track_id: draftTrackId ? Number(draftTrackId) : null,
        pending_review: true,
      });
      setDraftText("");
      setDraftOptions(["", "", "", ""]);
      setDraftCorrect(0);
      setDraftArticle("");
      setShowCreate(false);
      setFilter("pending");
      await load();
    } catch (e) {
      setErr(catchToMessage(e));
    }
  };

  return {
    filter,
    setFilter,
    trackFilter,
    setTrackFilter,
    tracks,
    questions,
    loading,
    busyId,
    showCreate,
    setShowCreate,
    draftText,
    setDraftText,
    draftOptions,
    setOptionAt,
    draftCorrect,
    setDraftCorrect,
    draftArticle,
    setDraftArticle,
    draftTrackId,
    setDraftTrackId,
    load,
    toggleReview,
    submitDraft,
  };
}
