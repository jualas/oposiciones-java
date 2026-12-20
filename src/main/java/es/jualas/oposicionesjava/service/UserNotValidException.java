package es.jualas.oposicionesjava.service;

public class UserNotValidException extends RuntimeException {

	public UserNotValidException() {
		super("Usuario no válido");
	}
}
