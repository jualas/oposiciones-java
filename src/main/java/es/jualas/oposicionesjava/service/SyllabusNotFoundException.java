package es.jualas.oposicionesjava.service;

public class SyllabusNotFoundException extends RuntimeException {

	public SyllabusNotFoundException() {
		super("Temario no encontrado");
	}
}
