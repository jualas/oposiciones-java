package es.jualas.oposicionesjava.service;

public class ContentPackageNotFoundException extends RuntimeException {

	public ContentPackageNotFoundException() {
		super("Ese paquete no está cargado");
	}
}
