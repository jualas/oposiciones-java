package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDateTime;

public record TutorMistakeOut(
		@JsonProperty("question_id") Integer questionId,
		String text,
		@JsonProperty("selected_index") int selectedIndex,
		@JsonProperty("created_at") LocalDateTime createdAt) {
}
