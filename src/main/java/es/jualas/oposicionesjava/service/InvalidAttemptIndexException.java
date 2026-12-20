package es.jualas.oposicionesjava.service;

public class InvalidAttemptIndexException extends RuntimeException {

	public InvalidAttemptIndexException() {
		super("Índice inválido");
	}
}
