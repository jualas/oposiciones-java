package es.jualas.oposicionesjava.service;

public class ApiTokenNotFoundException extends RuntimeException {

	public ApiTokenNotFoundException() {
		super("Token de API no encontrado");
	}
}
