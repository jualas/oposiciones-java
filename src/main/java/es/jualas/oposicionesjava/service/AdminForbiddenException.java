package es.jualas.oposicionesjava.service;

public class AdminForbiddenException extends RuntimeException {

	public AdminForbiddenException() {
		super("Solo administradores");
	}
}
