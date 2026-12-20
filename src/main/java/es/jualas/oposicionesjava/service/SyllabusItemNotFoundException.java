package es.jualas.oposicionesjava.service;

public class SyllabusItemNotFoundException extends RuntimeException {

	public SyllabusItemNotFoundException() {
		super("Ítem no encontrado");
	}
}
