package es.jualas.oposicionesjava.service;

public class InvalidCredentialsException extends RuntimeException {

	public InvalidCredentialsException() {
		super("Credenciales inválidas");
	}
}
