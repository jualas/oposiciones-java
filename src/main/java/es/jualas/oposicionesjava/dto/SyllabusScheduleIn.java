package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

public record SyllabusScheduleIn(
		@JsonProperty("opens_at") @NotBlank String opensAt) {
}
