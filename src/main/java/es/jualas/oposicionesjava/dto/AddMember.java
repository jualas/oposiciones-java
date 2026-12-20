package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddMember(
		@JsonProperty("user_email") @NotBlank @Email @Size(max = 320) String userEmail) {

	public AddMember {
		if (userEmail != null) {
			userEmail = userEmail.trim();
		}
	}
}
