package es.jualas.oposicionesjava.service;

public class TrackMissingException extends RuntimeException {

	public TrackMissingException() {
		super("Itinerario no encontrado");
	}
}
