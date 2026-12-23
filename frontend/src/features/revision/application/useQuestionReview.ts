import { useCallback, useEffect, useState } from "react";
import { catchToMessage } from "../../../shared/api/errors";
import type { ExamTrack, QuestionOut, QuestionSource, ReviewStatus } from "../../../shared/api/types";
import {
  createDraftQuestion,
  listQuestions,
  listReviewTracks,
  reviewQuestion,
} from "../data/reviewApi";

export const PAGE_SIZE = 20;

export function useQuestionReview(token: string, setErr: (value: string | null) => void) {
  const [filter, setFilterValue] = useState<ReviewStatus>("pending");
  const [trackFilter, setTrackFilterValue] = useState("");
  const [sourceFilter, setSourceFilterValue] = useState<QuestionSource | "">("");
  const [page, setPage] = useState(0);
  const [total, setTotal] = useState(0);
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
      const result = await listQuestions(token, {
        status: filter,
        trackId: trackFilter ? Number(trackFilter) : undefined,
        source: sourceFilter || undefined,
        page,
        size: PAGE_SIZE,
      });
      setTotal(result.total);
      // Al vaciar la última página se vuelve a la última que tenga preguntas.
      const lastPage = Math.max(0, Math.ceil(result.total / PAGE_SIZE) - 1);
      if (page > lastPage) {
        setPage(lastPage);
        return;
      }
      setQuestions(result.items);
    } catch (e) {
      setErr(catchToMessage(e));
    } finally {
      setLoading(false);
    }
  }, [token, filter, trackFilter, sourceFilter, page, setErr]);

  useEffect(() => {
    void load();
  }, [load]);

  const setFilter = (value: ReviewStatus) => {
    setFilterValue(value);
    setPage(0);
  };
  const setTrackFilter = (value: string) => {
    setTrackFilterValue(value);
    setPage(0);
  };
  const setSourceFilter = (value: QuestionSource | "") => {
    setSourceFilterValue(value);
    setPage(0);
  };

  const review = async (question: QuestionOut, nextPending: boolean, discarded = false) => {
    setErr(null);
    setBusyId(question.id);
    try {
      await reviewQuestion(token, question.id, nextPending, discarded);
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
    sourceFilter,
    setSourceFilter,
    page,
    setPage,
    total,
    pageCount: Math.max(1, Math.ceil(total / PAGE_SIZE)),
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
    review,
    submitDraft,
  };
}
