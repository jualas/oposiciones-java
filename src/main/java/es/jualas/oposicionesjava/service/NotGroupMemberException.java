package es.jualas.oposicionesjava.service;

public class NotGroupMemberException extends RuntimeException {

	public NotGroupMemberException() {
		super("No pertenece a este grupo");
	}
}
