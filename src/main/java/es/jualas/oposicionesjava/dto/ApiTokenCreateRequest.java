package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ApiTokenCreateRequest(
		@NotBlank @Size(min = 1, max = 120) String name,
		@JsonProperty("expires_in_days") @Min(1) @Max(90) Integer expiresInDays) {

	public ApiTokenCreateRequest {
		if (name != null) {
			name = name.trim();
		}
		if (expiresInDays == null) {
			expiresInDays = 30;
		}
	}
}
