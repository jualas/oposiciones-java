package es.jualas.oposicionesjava.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/** Valida un paquete contra contracts/paquete-contenido.schema.json, copiado al classpath. */
@Component
public class ContentPackageSchema {

	private static final ObjectMapper MAPPER = new ObjectMapper();

	private final JsonNode root;

	public ContentPackageSchema() {
		this.root = load();
	}

	public void validate(JsonNode body) {
		if (body == null || body.isNull()) {
			throw new InvalidContentPackageException("El paquete está vacío");
		}
		List<String> errors = new ArrayList<>();
		validate(root, body, "$", errors);
		if (!errors.isEmpty()) {
			throw new InvalidContentPackageException(errors.getFirst());
		}
	}

	private void validate(JsonNode schema, JsonNode value, String at, List<String> errors) {
		schema = resolve(schema);
		if (schema.has("const") && !schema.get("const").equals(value)) {
			errors.add(at + " no coincide con el valor exigido");
			return;
		}
		if (schema.has("enum") && !contains(schema.get("enum"), value)) {
			errors.add(at + " fuera de los valores permitidos");
			return;
		}
		if (schema.has("type") && schema.get("type").isArray()) {
			for (JsonNode option : schema.get("type")) {
				List<String> nested = new ArrayList<>();
				validateType(option.asText(), schema, value, at, nested);
				if (nested.isEmpty()) {
					return;
				}
			}
			errors.add(at + " no tiene un tipo permitido");
			return;
		}
		String type = schema.path("type").asText("");
		validateType(type, schema, value, at, errors);
	}

	private void validateType(String type, JsonNode schema, JsonNode value, String at, List<String> errors) {
		switch (type) {
			case "object" -> validateObject(schema, value, at, errors);
			case "array" -> validateArray(schema, value, at, errors);
			case "string" -> validateString(schema, value, at, errors);
			case "integer" -> validateInteger(schema, value, at, errors);
			case "null" -> {
				if (!value.isNull()) {
					errors.add(at + " no es null");
				}
			}
			case "" -> {
			}
			default -> errors.add(at + " tipo de esquema no soportado");
		}
	}

	private void validateObject(JsonNode schema, JsonNode value, String at, List<String> errors) {
		if (!value.isObject()) {
			errors.add(at + " no es un objeto");
			return;
		}
		for (JsonNode required : schema.path("required")) {
			if (!value.has(required.asText()) || value.get(required.asText()).isMissingNode()) {
				errors.add(at + " falta " + required.asText());
			}
		}
		JsonNode properties = schema.path("properties");
		Iterator<String> names = value.fieldNames();
		while (names.hasNext()) {
			String name = names.next();
			JsonNode property = properties.get(name);
			if (property == null) {
				if (schema.path("additionalProperties").isBoolean() && !schema.path("additionalProperties").booleanValue()) {
					errors.add(at + " propiedad no permitida: " + name);
				}
				continue;
			}
			validate(property, value.get(name), at + "." + name, errors);
		}
	}

	private void validateArray(JsonNode schema, JsonNode value, String at, List<String> errors) {
		if (!value.isArray()) {
			errors.add(at + " no es una lista");
			return;
		}
		if (schema.has("minItems") && value.size() < schema.get("minItems").asInt()) {
			errors.add(at + " tiene menos elementos de los permitidos");
		}
		if (schema.has("maxItems") && value.size() > schema.get("maxItems").asInt()) {
			errors.add(at + " tiene más elementos de los permitidos");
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
			errors.add(at + " no es texto");
			return;
		}
		String text = value.asText();
		if (schema.has("minLength") && text.length() < schema.get("minLength").asInt()) {
			errors.add(at + " es demasiado corto");
		}
		if (schema.has("maxLength") && text.length() > schema.get("maxLength").asInt()) {
			errors.add(at + " es demasiado largo");
		}
		if (schema.has("pattern") && !Pattern.compile(schema.get("pattern").asText()).matcher(text).matches()) {
			errors.add(at + " no cumple el formato");
		}
		if ("date-time".equals(schema.path("format").asText())) {
			try {
				OffsetDateTime.parse(text);
			}
			catch (DateTimeParseException ex) {
				errors.add(at + " no es una fecha con zona");
			}
		}
	}

	private void validateInteger(JsonNode schema, JsonNode value, String at, List<String> errors) {
		if (!value.isIntegralNumber() || !value.canConvertToInt()) {
			errors.add(at + " no es un entero");
			return;
		}
		int number = value.intValue();
		if (schema.has("minimum") && number < schema.get("minimum").asInt()) {
			errors.add(at + " queda por debajo del mínimo");
		}
		if (schema.has("maximum") && number > schema.get("maximum").asInt()) {
			errors.add(at + " supera el máximo");
		}
	}

	private JsonNode resolve(JsonNode schema) {
		if (!schema.has("$ref")) {
			return schema;
		}
		String ref = schema.get("$ref").asText();
		if (!ref.startsWith("#/")) {
			throw new InvalidContentPackageException("El esquema del paquete no es válido");
		}
		JsonNode resolved = root.at(ref.substring(1));
		if (resolved.isMissingNode()) {
			throw new InvalidContentPackageException("El esquema del paquete no es válido");
		}
		return resolve(resolved);
	}

	private static boolean contains(JsonNode values, JsonNode value) {
		for (JsonNode candidate : values) {
			if (candidate.equals(value)) {
				return true;
			}
		}
		return false;
	}

	private static JsonNode load() {
		try (InputStream in = new ClassPathResource("contracts/paquete-contenido.schema.json").getInputStream()) {
			return MAPPER.readTree(in);
		}
		catch (IOException ex) {
			throw new IllegalStateException("No se pudo leer el esquema del paquete de contenido");
		}
	}
}
