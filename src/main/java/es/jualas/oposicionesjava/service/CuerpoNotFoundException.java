package es.jualas.oposicionesjava.service;

public class CuerpoNotFoundException extends RuntimeException {

	public CuerpoNotFoundException() {
		super("Cuerpo no encontrado");
	}
}
