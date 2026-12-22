package es.jualas.oposicionesjava.service;

public class McpUnknownToolException extends RuntimeException {

	public McpUnknownToolException() {
		super("Herramienta no disponible");
	}
}
