package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.repository.UserRepository;

final class ActiveUsers {

	private ActiveUsers() {
	}

	static User require(UserRepository users, Integer userId) {
		User user = users.findById(userId).orElseThrow(UserNotValidException::new);
		if (!user.isActive()) {
			throw new UserNotValidException();
		}
		return user;
	}
}
