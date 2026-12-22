package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record CuerpoCatalogItemOut(
		String id,
		String slug,
		String nombre,
		String familia,
		String grupo,
		String codigo,
		String organo,
		String sector,
		String nivel,
		String titulacion,
		String acceso,
		String enlace,
		List<String> fuentes,
		String nota,
		boolean preparable,
		@JsonProperty("track_id") Integer trackId,
		@JsonProperty("track_published") Boolean trackPublished) {
}
