package es.jualas.oposicionesjava.service;

public class UserConvocatoriaAlreadyExistsException extends RuntimeException {
	public UserConvocatoriaAlreadyExistsException() {
		super("Ya estás siguiendo esta convocatoria");
	}
}
