package es.jualas.oposicionesjava.service;

public class TrackNotAssignableException extends RuntimeException {

	public TrackNotAssignableException() {
		super("Itinerario no publicado o no activado para su cuenta");
	}
}
