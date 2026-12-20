package es.jualas.oposicionesjava.service;

public class EntitlementAlreadyGrantedException extends RuntimeException {

	public EntitlementAlreadyGrantedException() {
		super("Ya estaba activado");
	}
}
