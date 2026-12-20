package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EntitlementCreate(
		@JsonProperty("trainer_email") @NotBlank @Email @Size(max = 320) String trainerEmail,
		@JsonProperty("track_id") @NotNull Integer trackId) {

	public EntitlementCreate {
		if (trainerEmail != null) {
			trainerEmail = trainerEmail.trim();
		}
	}
}
