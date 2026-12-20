package es.jualas.oposicionesjava.service;

public class EntitlementNotFoundException extends RuntimeException {

	public EntitlementNotFoundException() {
		super("Entitlement no encontrado");
	}
}
