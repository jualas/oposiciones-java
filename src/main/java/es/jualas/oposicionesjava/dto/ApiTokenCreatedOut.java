package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.ApiToken;
import java.time.LocalDateTime;

public record ApiTokenCreatedOut(
		Integer id,
		String name,
		@JsonProperty("token_prefix") String tokenPrefix,
		String scope,
		String token,
		@JsonProperty("created_at") LocalDateTime createdAt,
		@JsonProperty("expires_at") LocalDateTime expiresAt) {

	public static ApiTokenCreatedOut from(ApiToken entity, String rawToken) {
		return new ApiTokenCreatedOut(
			entity.getId(),
			entity.getName(),
			entity.getTokenPrefix(),
			entity.getScope(),
			rawToken,
			entity.getCreatedAt(),
			entity.getExpiresAt());
	}
}
