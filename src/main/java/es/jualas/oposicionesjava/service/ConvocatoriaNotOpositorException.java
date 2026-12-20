package es.jualas.oposicionesjava.service;

public class ConvocatoriaNotOpositorException extends RuntimeException {

	public ConvocatoriaNotOpositorException() {
		super("La convocatoria solo aplica a opositores");
	}
}
