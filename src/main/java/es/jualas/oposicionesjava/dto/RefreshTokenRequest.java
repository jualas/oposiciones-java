package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RefreshTokenRequest(
		@JsonProperty("refresh_token") @NotBlank @Size(min = 16, max = 256) String refreshToken) {
}
