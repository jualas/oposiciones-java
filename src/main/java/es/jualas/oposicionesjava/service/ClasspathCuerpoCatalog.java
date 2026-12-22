package es.jualas.oposicionesjava.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

@Component
public class ClasspathCuerpoCatalog implements CuerpoCatalog {

	private final ObjectMapper mapper = new ObjectMapper();
	private volatile CatalogDocument cached;

	@Override
	public CatalogDocument load() {
		CatalogDocument current = cached;
		if (current != null) {
			return current;
		}
		synchronized (this) {
			if (cached == null) {
				cached = read();
			}
			return cached;
		}
	}

	private CatalogDocument read() {
		ClassPathResource resource = new ClassPathResource("catalog/cuerpos_catalogo.json");
		try (InputStream in = resource.getInputStream()) {
			JsonNode root = mapper.readTree(in);
			List<CuerpoFicha> cuerpos = new ArrayList<>();
			for (JsonNode item : root.path("cuerpos")) {
				cuerpos.add(ficha(item));
			}
			return new CatalogDocument(
				text(root, "consultado"),
				text(root, "alcance"),
				strings(root.path("fuera_de_este_catalogo")),
				objectMap(root.path("acceso_comun")),
				List.copyOf(cuerpos));
		}
		catch (IOException ex) {
			throw new CatalogUnavailableException();
		}
	}

	private static CuerpoFicha ficha(JsonNode item) {
		return new CuerpoFicha(
			text(item, "id"),
			text(item, "slug"),
			text(item, "nombre"),
			text(item, "familia"),
			nullable(item, "grupo"),
			nullable(item, "codigo"),
			text(item, "organo"),
			text(item, "sector"),
			text(item, "nivel"),
			text(item, "titulacion"),
			text(item, "acceso"),
			text(item, "enlace"),
			strings(item.path("fuentes")),
			nullable(item, "nota"),
			!item.has("preparable") || item.path("preparable").asBoolean(true));
	}

	private static String text(JsonNode node, String field) {
		JsonNode value = node.get(field);
		return value == null || value.isNull() ? "" : value.asText();
	}

	private static String nullable(JsonNode node, String field) {
		JsonNode value = node.get(field);
		if (value == null || value.isNull()) {
			return null;
		}
		String text = value.asText();
		return text.isBlank() ? null : text;
	}

	private static List<String> strings(JsonNode node) {
		List<String> values = new ArrayList<>();
		if (node != null && node.isArray()) {
			for (JsonNode item : node) {
				values.add(item.asText());
			}
		}
		return List.copyOf(values);
	}

	private static Map<String, Object> objectMap(JsonNode node) {
		Map<String, Object> values = new LinkedHashMap<>();
		if (node != null && node.isObject()) {
			node.fields().forEachRemaining(entry -> values.put(entry.getKey(), entry.getValue().asText()));
		}
		return Map.copyOf(values);
	}
}
