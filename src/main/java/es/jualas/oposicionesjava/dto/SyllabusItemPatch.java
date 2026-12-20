package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;

public record SyllabusItemPatch(
		@Size(min = 1, max = 400) String title,
		String body,
		@JsonProperty("sort_order") Integer sortOrder) {
}
