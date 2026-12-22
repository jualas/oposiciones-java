package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.repository.UserRepository;

final class TrainerAccess {

	private TrainerAccess() {
	}

	static User requireFormador(UserRepository users, Integer userId) {
		User user = ActiveUsers.require(users, userId);
		if (user.getRole() != UserRole.formador && user.getRole() != UserRole.administrador) {
			throw new TrainerForbiddenException();
		}
		return user;
	}
}
