package es.jualas.oposicionesjava.service;

public class InactiveUserException extends RuntimeException {

	public InactiveUserException() {
		super("Usuario inactivo");
	}
}
