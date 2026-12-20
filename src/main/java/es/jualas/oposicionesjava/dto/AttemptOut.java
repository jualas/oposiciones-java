package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.Attempt;
import es.jualas.oposicionesjava.domain.Question;
import java.time.LocalDateTime;

public record AttemptOut(
		Integer id,
		@JsonProperty("question_id") Integer questionId,
		@JsonProperty("selected_index") int selectedIndex,
		@JsonProperty("is_correct") boolean correct,
		@JsonProperty("correct_index") int correctIndex,
		@JsonProperty("created_at") LocalDateTime createdAt,
		@JsonProperty("convocatoria_id") String convocatoriaId) {

	public static AttemptOut from(Attempt attempt) {
		Question question = attempt.getQuestion();
		return new AttemptOut(
			attempt.getId(),
			question == null ? null : question.getId(),
			attempt.getSelectedIndex(),
			attempt.isCorrect(),
			question == null ? 0 : question.getCorrectIndex(),
			attempt.getCreatedAt(),
			attempt.getConvocatoriaId());
	}
}
