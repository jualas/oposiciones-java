package es.jualas.oposicionesjava.service;

public class ContentPackageConflictException extends RuntimeException {

	public ContentPackageConflictException() {
		super("Ese package_id ya está importado con otro contenido");
	}
}
