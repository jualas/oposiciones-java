package es.jualas.oposicionesjava.service;

public class GroupNotFoundException extends RuntimeException {

	public GroupNotFoundException() {
		super("Grupo no encontrado");
	}
}
