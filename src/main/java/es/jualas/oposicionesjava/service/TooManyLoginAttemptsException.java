package es.jualas.oposicionesjava.service;

public class TooManyLoginAttemptsException extends RuntimeException {

	public TooManyLoginAttemptsException() {
		super("Demasiados intentos de acceso");
	}
}
