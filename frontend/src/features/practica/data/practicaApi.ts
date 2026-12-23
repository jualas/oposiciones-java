import { api, contractUrl } from "../../../shared/api/client";
import type { AttemptOut, ExamTrack, Question, TrackTopic } from "../../../shared/api/types";

export function loadPracticeTracks(token: string): Promise<ExamTrack[]> {
  return api<ExamTrack[]>(contractUrl("/api/exam-tracks"), { token });
}

export function loadPracticeTopics(token: string, trackId: number): Promise<TrackTopic[]> {
  return api<TrackTopic[]>(contractUrl("/api/exam-tracks/{track_id}/topics", { track_id: trackId }), {
    token,
  });
}

export function loadPracticeQuestions(
  token: string,
  limit = 5,
  trackId?: number,
  syllabusUid?: string,
): Promise<Question[]> {
  return api<Question[]>(
    contractUrl("/api/questions/practice", {}, { limit, track_id: trackId, syllabus_uid: syllabusUid }),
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

