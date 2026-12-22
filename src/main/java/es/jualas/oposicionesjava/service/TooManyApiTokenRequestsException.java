package es.jualas.oposicionesjava.service;

public class TooManyApiTokenRequestsException extends RuntimeException {

	public TooManyApiTokenRequestsException() {
		super("Demasiadas solicitudes de tokens; espera unos minutos");
	}
}
