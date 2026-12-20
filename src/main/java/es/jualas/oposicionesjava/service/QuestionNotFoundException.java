package es.jualas.oposicionesjava.service;

public class QuestionNotFoundException extends RuntimeException {

	public QuestionNotFoundException() {
		super("Pregunta no encontrada");
	}
}
