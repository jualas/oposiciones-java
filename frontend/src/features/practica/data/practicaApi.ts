import { api, contractUrl } from "../../../shared/api/client";
import type { AttemptOut, Question } from "../../../shared/api/types";

export function loadPracticeQuestions(token: string): Promise<Question[]> {
  return api<Question[]>(contractUrl("/api/questions/practice", {}, { limit: 3 }), { token });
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
