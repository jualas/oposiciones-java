package es.jualas.oposicionesjava.service;

import java.util.List;
import java.util.Map;

/** Catálogo de cuerpos. La lectura del fichero queda fuera del caso de uso. */
public interface CuerpoCatalog {

	CatalogDocument load();

	record CatalogDocument(
			String consultado,
			String alcance,
			List<String> fueraDeEsteCatalogo,
			Map<String, Object> accesoComun,
			List<CuerpoFicha> cuerpos) {
	}

	record CuerpoFicha(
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
			boolean preparable) {
	}
}
