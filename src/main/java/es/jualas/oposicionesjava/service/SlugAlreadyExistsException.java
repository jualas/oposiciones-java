package es.jualas.oposicionesjava.service;

public class SlugAlreadyExistsException extends RuntimeException {

	public SlugAlreadyExistsException() {
		super("Slug ya existente");
	}
}
