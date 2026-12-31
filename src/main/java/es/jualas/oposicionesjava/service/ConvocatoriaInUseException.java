package es.jualas.oposicionesjava.service;

public class ConvocatoriaInUseException extends RuntimeException {
	public ConvocatoriaInUseException() {
		super("Hay opositores que siguen esta convocatoria: no se puede eliminar. "
			+ "Despublícala para que deje de ofrecerse sin que pierdan su seguimiento.");
	}
}
