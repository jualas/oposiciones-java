package es.jualas.oposicionesjava.service;

public class McpRateLimitedException extends RuntimeException {

	public McpRateLimitedException() {
		super("Demasiadas peticiones del asistente");
	}
}
