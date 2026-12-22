package es.jualas.oposicionesjava.service;

public class ApiTokenLimitExceededException extends RuntimeException {

	public ApiTokenLimitExceededException() {
		super("Se ha alcanzado el límite de tokens activos; revoca alguno antes de crear uno nuevo");
	}
}
