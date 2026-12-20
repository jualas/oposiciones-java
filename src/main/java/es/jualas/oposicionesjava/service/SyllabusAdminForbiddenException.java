package es.jualas.oposicionesjava.service;

public class SyllabusAdminForbiddenException extends RuntimeException {

	public SyllabusAdminForbiddenException() {
		super("Solo alumnos del grupo");
	}
}
