package es.jualas.oposicionesjava.service;

/** La práctica no mezcla bancos de oposiciones distintas. */
public class TrackRequiredException extends RuntimeException {

	public TrackRequiredException() {
		super("Elige una oposición para practicar");
	}
}
