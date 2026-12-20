package es.jualas.oposicionesjava.service;

public class UserMustRegisterException extends RuntimeException {

	public UserMustRegisterException() {
		super("El usuario debe registrarse primero");
	}
}
