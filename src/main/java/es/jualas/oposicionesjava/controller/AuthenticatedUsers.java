package es.jualas.oposicionesjava.controller;

import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.service.UserNotValidException;
import org.springframework.security.oauth2.jwt.Jwt;

final class AuthenticatedUsers {

	private AuthenticatedUsers() {
	}

	static Integer uid(Jwt jwt) {
		Object uid = jwt.getClaim("uid");
		if (uid instanceof Number number) {
			return number.intValue();
		}
		throw new UserNotValidException();
	}

	static UserRole activeRole(Jwt jwt) {
		String role = jwt.getClaimAsString("role");
		if (role == null || role.isBlank()) {
			return null;
		}
		try {
			return UserRole.valueOf(role);
		}
		catch (IllegalArgumentException ex) {
			return null;
		}
	}

	static boolean isApiToken(Jwt jwt) {
		return "api_token".equals(jwt.getClaimAsString("auth_method"));
	}
}

