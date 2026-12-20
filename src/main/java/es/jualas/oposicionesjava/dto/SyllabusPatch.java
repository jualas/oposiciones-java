package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;

public record SyllabusPatch(
		@Size(min = 1, max = 300) String title,
		@JsonProperty("track_id") Integer trackId) {
}
