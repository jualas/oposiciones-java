package es.jualas.oposicionesjava.service;

public class ConvocatoriaMilestoneNotFoundException extends RuntimeException {
	public ConvocatoriaMilestoneNotFoundException() {
		super("Hito de convocatoria no encontrado");
	}
}
