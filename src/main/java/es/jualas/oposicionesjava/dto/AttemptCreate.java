package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AttemptCreate(
		@JsonProperty("question_id") @NotNull Integer questionId,
		@JsonProperty("selected_index") @NotNull @Min(0) Integer selectedIndex) {
}
