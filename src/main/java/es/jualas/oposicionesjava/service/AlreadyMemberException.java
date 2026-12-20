package es.jualas.oposicionesjava.service;

public class AlreadyMemberException extends RuntimeException {

	public AlreadyMemberException() {
		super("Ya es miembro");
	}
}
