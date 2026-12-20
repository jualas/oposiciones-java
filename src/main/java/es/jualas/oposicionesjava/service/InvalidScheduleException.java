package es.jualas.oposicionesjava.service;

public class InvalidScheduleException extends RuntimeException {

	public InvalidScheduleException() {
		super("opens_at no es una fecha válida");
	}
}
