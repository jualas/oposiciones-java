package es.jualas.oposicionesjava.controller;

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
}
