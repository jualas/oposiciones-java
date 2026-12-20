package es.jualas.oposicionesjava.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(String secret, long expirationMinutes) {

	public JwtProperties {
		if (secret == null || secret.length() < 32) {
			throw new IllegalStateException("JWT_SECRET debe tener al menos 32 caracteres");
		}
		if (expirationMinutes <= 0) {
			expirationMinutes = 10_080;
		}
	}
}
