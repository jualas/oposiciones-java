package es.jualas.oposicionesjava.service;

public class CatalogUnavailableException extends RuntimeException {

	public CatalogUnavailableException() {
		super("El catálogo de cuerpos no está disponible");
	}
}
