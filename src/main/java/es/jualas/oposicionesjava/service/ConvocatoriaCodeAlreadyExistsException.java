package es.jualas.oposicionesjava.service;

public class ConvocatoriaCodeAlreadyExistsException extends RuntimeException {
	public ConvocatoriaCodeAlreadyExistsException() {
		super("Ya existe una convocatoria con ese código");
	}
}
