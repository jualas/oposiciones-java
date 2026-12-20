package es.jualas.oposicionesjava.service;

public class TrainerForbiddenException extends RuntimeException {

	public TrainerForbiddenException() {
		super("No autorizado para esta acción");
	}
}
