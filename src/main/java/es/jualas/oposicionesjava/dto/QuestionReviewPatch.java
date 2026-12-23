package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

public record QuestionReviewPatch(
		@JsonProperty("pending_review") @NotNull Boolean pendingReview,
		Boolean discarded) {
}
