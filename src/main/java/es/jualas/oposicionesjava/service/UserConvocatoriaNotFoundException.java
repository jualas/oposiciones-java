package es.jualas.oposicionesjava.service;

public class UserConvocatoriaNotFoundException extends RuntimeException {
	public UserConvocatoriaNotFoundException() {
		super("Seguimiento de convocatoria no encontrado");
	}
}
