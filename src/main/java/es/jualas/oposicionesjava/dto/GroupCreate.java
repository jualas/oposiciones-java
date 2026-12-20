package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GroupCreate(
		@NotBlank @Size(max = 200) String name,
		String description,
		@JsonProperty("syllabus_label") @Size(max = 200) String syllabusLabel,
		@JsonProperty("track_id") Integer trackId) {
}
