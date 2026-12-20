package es.jualas.oposicionesjava;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Compara respuestas HTTP con el OpenAPI guardado en contracts/openapi.json. */
final class OpenApiContract {

	private static final ObjectMapper MAPPER = new ObjectMapper();

	private final JsonNode root;

	OpenApiContract(Path spec) throws IOException {
		this.root = MAPPER.readTree(spec.toFile());
	}

	Set<String> implementedOperations() {
		Set<String> operations = new LinkedHashSet<>();
		Iterator<String> paths = root.path("paths").fieldNames();
		while (paths.hasNext()) {
			String path = paths.next();
			Iterator<String> methods = root.path("paths").path(path).fieldNames();
			while (methods.hasNext()) {
				operations.add(methods.next().toUpperCase(Locale.ROOT) + " " + path);
			}
		}
		return operations;
	}

	void assertSuccess(String method, String path, int status, String body) {
		JsonNode operation = root.path("paths").path(path).path(method.toLowerCase(Locale.ROOT));
		if (operation.isMissingNode()) {
			throw new AssertionError("Operación ausente del contrato: " + method + " " + path);
		}
		JsonNode response = operation.path("responses").path(Integer.toString(status));
		if (response.isMissingNode()) {
			throw new AssertionError(method + " " + path + " devolvió " + status + ", no documentado en el contrato");
		}
		JsonNode schema = response.path("content").path("application/json").path("schema");
		if (schema.isMissingNode()) {
			if (body != null && !body.isBlank()) {
				throw new AssertionError(method + " " + path + " " + status + " no declara cuerpo JSON");
			}
			return;
		}
		if (body == null || body.isBlank()) {
			throw new AssertionError(method + " " + path + " " + status + " sin cuerpo JSON");
		}
		JsonNode value;
		try {
			value = MAPPER.readTree(body);
		}
		catch (IOException ex) {
			throw new AssertionError(method + " " + path + " no devolvió JSON", ex);
		}
		List<String> errors = new ArrayList<>();
		validate(schema, value, "$", errors);
		if (!errors.isEmpty()) {
			throw new AssertionError(method + " " + path + " no cumple el contrato: " + String.join("; ", errors));
		}
	}

	private void validate(JsonNode schema, JsonNode value, String at, List<String> errors) {
		schema = resolve(schema);
		if (schema.has("anyOf")) {
			for (JsonNode option : schema.get("anyOf")) {
				List<String> nested = new ArrayList<>();
				validate(option, value, at, nested);
				if (nested.isEmpty()) {
					return;
				}
			}
			errors.add(at + " no encaja en anyOf");
			return;
		}
		if (schema.has("enum") && !enumContains(schema.get("enum"), value)) {
			errors.add(at + " fuera del enum");
			return;
		}
		String type = schema.path("type").asText("");
		switch (type) {
			case "object" -> validateObject(schema, value, at, errors);
			case "array" -> validateArray(schema, value, at, errors);
			case "string" -> validateString(schema, value, at, errors);
			case "integer" -> {
				if (!value.isIntegralNumber()) {
					errors.add(at + " no es integer");
				}
			}
			case "number" -> {
				if (!value.isNumber()) {
					errors.add(at + " no es number");
				}
			}
			case "boolean" -> {
				if (!value.isBoolean()) {
					errors.add(at + " no es boolean");
				}
			}
			case "null" -> {
				if (!value.isNull()) {
					errors.add(at + " no es null");
				}
			}
			case "" -> {
				// Esquema vacío: el contrato lo usa en weak_articles.
			}
			default -> errors.add(at + " tipo de esquema no soportado: " + type);
		}
	}

	private void validateObject(JsonNode schema, JsonNode value, String at, List<String> errors) {
		if (!value.isObject()) {
			errors.add(at + " no es object");
			return;
		}
		for (JsonNode required : schema.path("required")) {
			if (!value.has(required.asText())) {
				errors.add(at + " falta " + required.asText());
			}
		}
		JsonNode properties = schema.path("properties");
		Iterator<String> names = value.fieldNames();
		while (names.hasNext()) {
			String name = names.next();
			JsonNode property = properties.get(name);
			if (property != null) {
				validate(property, value.get(name), at + "." + name, errors);
				continue;
			}
			JsonNode additional = schema.get("additionalProperties");
			if (additional == null || additional.isBoolean() && additional.booleanValue()) {
				continue;
			}
			if (additional.isBoolean()) {
				errors.add(at + " propiedad no permitida: " + name);
				continue;
			}
			validate(additional, value.get(name), at + "." + name, errors);
		}
	}

	private void validateArray(JsonNode schema, JsonNode value, String at, List<String> errors) {
		if (!value.isArray()) {
			errors.add(at + " no es array");
			return;
		}
		JsonNode items = schema.get("items");
		if (items == null) {
			return;
		}
		for (int i = 0; i < value.size(); i++) {
			validate(items, value.get(i), at + "[" + i + "]", errors);
		}
	}

	private void validateString(JsonNode schema, JsonNode value, String at, List<String> errors) {
		if (!value.isTextual()) {
			errors.add(at + " no es string");
			return;
		}
		if (!"date-time".equals(schema.path("format").asText())) {
			return;
		}
		String text = value.asText();
		try {
			OffsetDateTime.parse(text);
			return;
		}
		catch (DateTimeParseException ignored) {
			// El contrato marca date-time; las columnas TIMESTAMP salen sin zona, como en FastAPI.
		}
		try {
			LocalDateTime.parse(text);
		}
		catch (DateTimeParseException ex) {
			errors.add(at + " no es date-time");
		}
	}

	private JsonNode resolve(JsonNode schema) {
		if (!schema.has("$ref")) {
			return schema;
		}
		String ref = schema.get("$ref").asText();
		if (!ref.startsWith("#/")) {
			throw new AssertionError("Referencia externa no soportada: " + ref);
		}
		JsonNode resolved = root.at(ref.substring(1));
		if (resolved.isMissingNode()) {
			throw new AssertionError("Referencia rota: " + ref);
		}
		return resolve(resolved);
	}

	private static boolean enumContains(JsonNode values, JsonNode value) {
		for (JsonNode candidate : values) {
			if (candidate.equals(value)) {
				return true;
			}
		}
		return false;
	}
}
