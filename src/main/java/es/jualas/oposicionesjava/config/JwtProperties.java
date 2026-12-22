package es.jualas.oposicionesjava.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, long expirationMinutes, long refreshExpirationDays) {

	public JwtProperties {
		if (secret == null || secret.length() < 32) {
			throw new IllegalStateException("JWT_SECRET debe tener al menos 32 caracteres");
		}
		if (expirationMinutes <= 0) {
			expirationMinutes = 60;
		}
		if (refreshExpirationDays <= 0) {
			refreshExpirationDays = 7;
		}
	}
}

