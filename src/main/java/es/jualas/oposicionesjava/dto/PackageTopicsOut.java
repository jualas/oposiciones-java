package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** {@code kept}: preguntas que ya tenían tema y no se han tocado. */
public record PackageTopicsOut(
		@JsonProperty("package_id") String packageId,
		@JsonProperty("track_id") Integer trackId,
		int updated,
		int kept) {
}
