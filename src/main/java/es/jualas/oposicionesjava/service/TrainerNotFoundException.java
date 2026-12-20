package es.jualas.oposicionesjava.service;

public class TrainerNotFoundException extends RuntimeException {

	public TrainerNotFoundException() {
		super("Formador no encontrado con ese email");
	}
}
