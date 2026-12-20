package es.jualas.oposicionesjava.service;

public class MemberNotOpositorException extends RuntimeException {

	public MemberNotOpositorException() {
		super("Solo se añaden opositores al grupo");
	}
}
