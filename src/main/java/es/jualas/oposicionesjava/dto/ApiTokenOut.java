package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.ApiToken;
import java.time.LocalDateTime;

public record ApiTokenOut(
		Integer id,
		String name,
		@JsonProperty("token_prefix") String tokenPrefix,
		String scope,
		@JsonProperty("created_at") LocalDateTime createdAt,
		@JsonProperty("expires_at") LocalDateTime expiresAt,
		@JsonProperty("revoked_at") LocalDateTime revokedAt,
		@JsonProperty("last_used_at") LocalDateTime lastUsedAt) {

	public static ApiTokenOut from(ApiToken token) {
		return new ApiTokenOut(
			token.getId(),
			token.getName(),
			token.getTokenPrefix(),
			token.getScope(),
			token.getCreatedAt(),
			token.getExpiresAt(),
			token.getRevokedAt(),
			token.getLastUsedAt());
	}
}
