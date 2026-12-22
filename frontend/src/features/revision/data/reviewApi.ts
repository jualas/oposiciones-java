import { api, contractUrl } from "../../../shared/api/client";
import type { ExamTrack, QuestionOut } from "../../../shared/api/types";

export function listQuestions(
  token: string,
  filters: { pendingReview?: boolean; trackId?: number } = {},
): Promise<QuestionOut[]> {
  const query: Record<string, string | number | undefined> = {};
  if (filters.pendingReview !== undefined) {
    query.pending_review = filters.pendingReview ? "true" : "false";
  }
  if (filters.trackId !== undefined) {
    query.track_id = filters.trackId;
  }
  return api<QuestionOut[]>(contractUrl("/api/questions", {}, query), { token });
}

export function reviewQuestion(
  token: string,
  questionId: number,
  pendingReview: boolean,
): Promise<QuestionOut> {
  return api<QuestionOut>(
    contractUrl("/api/questions/{question_id}/review", { question_id: questionId }),
    {
      method: "PATCH",
      token,
      body: JSON.stringify({ pending_review: pendingReview }),
    },
  );
}

export function createDraftQuestion(
  token: string,
  payload: {
    text: string;
    options: string[];
    correct_index: number;
    article_ref: string | null;
    track_id: number | null;
    pending_review: boolean;
  },
): Promise<QuestionOut> {
  return api<QuestionOut>(contractUrl("/api/questions"), {
    method: "POST",
    token,
    body: JSON.stringify({
      ...payload,
      source: "generated",
      group_id: null,
    }),
  });
}

export function listReviewTracks(token: string): Promise<ExamTrack[]> {
  return api<ExamTrack[]>(contractUrl("/api/exam-tracks"), { token });
}
