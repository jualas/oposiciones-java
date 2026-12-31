package es.jualas.oposicionesjava.service;

public class ConvocatoriaNotFoundException extends RuntimeException {
	public ConvocatoriaNotFoundException() {
		super("Convocatoria no encontrada");
	}
}
