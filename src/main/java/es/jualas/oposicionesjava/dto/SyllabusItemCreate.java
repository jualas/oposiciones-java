package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SyllabusItemCreate(
		@NotBlank @Size(max = 400) String title,
		String body,
		@JsonProperty("sort_order") Integer sortOrder) {

	public SyllabusItemCreate {
		if (sortOrder == null) {
			sortOrder = 0;
		}
	}
}
