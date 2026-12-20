package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.repository.UserRepository;

final class AdminAccess {

	private AdminAccess() {
	}

	static User requireAdmin(UserRepository users, Integer userId) {
		User user = ActiveUsers.require(users, userId);
		if (user.getRole() != UserRole.administrador) {
			throw new AdminForbiddenException();
		}
		return user;
	}
}
