package es.jualas.oposicionesjava.domain;

public enum QuestionSource {
	seed,
	generated,
	imported,
	official,
	/** Valor heredado de la API anterior. Las filas nuevas no lo usan. */
	dify_generated
}
