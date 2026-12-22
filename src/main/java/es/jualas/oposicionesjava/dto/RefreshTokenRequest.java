package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RefreshTokenRequest(
		@JsonProperty("refresh_token") @NotBlank @Size(min = 16, max = 256) String refreshToken,
		@JsonProperty("active_role") UserRole activeRole) {

	public RefreshTokenRequest(String refreshToken) {
		this(refreshToken, null);
	}
}

