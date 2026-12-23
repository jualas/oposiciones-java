import { api, contractUrl } from "../../../shared/api/client";
import type {
  ExamTrack,
  QuestionOut,
  QuestionPageOut,
  QuestionSource,
  ReviewStatus,
  TrackTopic,
} from "../../../shared/api/types";

export function listQuestions(
  token: string,
  filters: {
    status: ReviewStatus;
    trackId?: number;
    source?: QuestionSource;
    page: number;
    size: number;
  },
): Promise<QuestionPageOut> {
  const query = {
    status: filters.status,
    track_id: filters.trackId,
    source: filters.source,
    page: filters.page,
    size: filters.size,
  };
  return api<QuestionPageOut>(contractUrl("/api/questions/review-queue", {}, query), { token });
}

export function reviewQuestion(
  token: string,
  questionId: number,
  pendingReview: boolean,
  discarded = false,
): Promise<QuestionOut> {
  return api<QuestionOut>(
    contractUrl("/api/questions/{question_id}/review", { question_id: questionId }),
    {
      method: "PATCH",
      token,
      body: JSON.stringify({ pending_review: pendingReview, discarded }),
    },
  );
}

export function changeQuestionTopic(
  token: string,
  questionId: number,
  syllabusUid: string | null,
): Promise<QuestionOut> {
  return api<QuestionOut>(
    contractUrl("/api/questions/{question_id}/topic", { question_id: questionId }),
    { method: "PATCH", token, body: JSON.stringify({ syllabus_uid: syllabusUid }) },
  );
}

export function listTrackTopics(token: string, trackId: number): Promise<TrackTopic[]> {
  return api<TrackTopic[]>(contractUrl("/api/exam-tracks/{track_id}/topics", { track_id: trackId }), {
    token,
  });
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
