package es.jualas.oposicionesjava.service;

public class RegistrationRoleNotAllowedException extends RuntimeException {

	public RegistrationRoleNotAllowedException() {
		super("Solo registro como opositor; contacte un formador para otro rol.");
	}
}
