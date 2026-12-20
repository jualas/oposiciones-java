package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.QuestionSource;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record QuestionCreate(
		@NotBlank String text,
		@NotNull @Size(min = 2, max = 10) List<@NotBlank String> options,
		@JsonProperty("correct_index") @NotNull @Min(0) Integer correctIndex,
		@JsonProperty("article_ref") @Size(max = 120) String articleRef,
		QuestionSource source,
		@JsonProperty("group_id") Integer groupId,
		@JsonProperty("track_id") Integer trackId,
		@JsonProperty("pending_review") Boolean pendingReview) {

	public QuestionCreate {
		if (source == null) {
			source = QuestionSource.imported;
		}
		if (pendingReview == null) {
			pendingReview = false;
		}
	}
}
