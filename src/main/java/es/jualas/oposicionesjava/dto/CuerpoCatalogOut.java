package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

public record CuerpoCatalogOut(
		String consultado,
		String alcance,
		@JsonProperty("fuera_de_este_catalogo") List<String> fueraDeEsteCatalogo,
		@JsonProperty("acceso_comun") Map<String, Object> accesoComun,
		int total,
		List<CuerpoCatalogItemOut> cuerpos) {
}
