import { api, contractUrl } from "../../../shared/api/client";
import type { AttemptOut, ExamTrack, Question } from "../../../shared/api/types";

export function loadPracticeTracks(token: string): Promise<ExamTrack[]> {
  return api<ExamTrack[]>(contractUrl("/api/exam-tracks"), { token });
}

export function loadPracticeQuestions(
  token: string,
  limit = 5,
  trackId?: number,
): Promise<Question[]> {
  return api<Question[]>(
    contractUrl("/api/questions/practice", {}, { limit, track_id: trackId }),
    { token },
  );
}

export function submitAttempt(
  token: string,
  questionId: number,
  selectedIndex: number,
): Promise<AttemptOut> {
  return api<AttemptOut>(contractUrl("/api/attempts"), {
    method: "POST",
    token,
    body: JSON.stringify({ question_id: questionId, selected_index: selectedIndex }),
  });
}

export function loadMyAttempts(token: string): Promise<AttemptOut[]> {
  return api<AttemptOut[]>(contractUrl("/api/attempts/mine"), { token });
}

