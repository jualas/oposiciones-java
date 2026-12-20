package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SyllabusCreate(
		@NotBlank @Size(max = 300) String title,
		@JsonProperty("track_id") Integer trackId) {
}
