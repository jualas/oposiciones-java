package es.jualas.oposicionesjava.service;

public class EmailAlreadyRegisteredException extends RuntimeException {

	public EmailAlreadyRegisteredException() {
		super("Email ya registrado");
	}
}
