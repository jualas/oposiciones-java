package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.config.JwtProperties;
import es.jualas.oposicionesjava.domain.User;
import java.time.Instant;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class TokenService {

	private final JwtEncoder encoder;
	private final JwtProperties properties;

	public TokenService(JwtEncoder encoder, JwtProperties properties) {
		this.encoder = encoder;
		this.properties = properties;
	}

	public long accessTokenTtlSeconds() {
		return properties.expirationMinutes() * 60;
	}

	public String createAccessToken(User user) {
		return createAccessToken(user, user.getRole());
	}

	public String createAccessToken(User user, es.jualas.oposicionesjava.domain.UserRole activeRole) {
		es.jualas.oposicionesjava.domain.UserRole effective = activeRole == null ? user.getRole() : activeRole;
		if (effective != user.getRole() && user.getRole() != es.jualas.oposicionesjava.domain.UserRole.administrador) {
			throw new AdminForbiddenException();
		}
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
			.subject(user.getEmail())
			.claim("uid", user.getId())
			.claim("role", effective.name())
			.claim("base_role", user.getRole().name())
			.issuedAt(now)
			.expiresAt(now.plusSeconds(accessTokenTtlSeconds()))
			.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}
}
