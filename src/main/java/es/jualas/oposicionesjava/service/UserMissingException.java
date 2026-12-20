package es.jualas.oposicionesjava.service;

public class UserMissingException extends RuntimeException {

	public UserMissingException() {
		super("Usuario no encontrado");
	}
}
