package es.jualas.oposicionesjava.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import es.jualas.oposicionesjava.config.McpProperties;
import es.jualas.oposicionesjava.domain.UserRole;
import java.net.URI;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

@Service
public class McpProtocolService {

	static final int MAX_BODY_BYTES = 64 * 1024;
	private static final Set<String> PROTOCOL_VERSIONS = Set.of(
		"2025-11-25",
		"2025-06-18",
		"2025-03-26",
		"2024-11-05");
	private static final Set<String> CHAT_ORIGINS = Set.of(
		"https://claude.ai",
		"https://www.claude.ai",
		"https://chatgpt.com",
		"https://chat.openai.com",
		"https://gemini.google.com");

	private final ObjectMapper mapper;
	private final McpToolService tools;
	private final McpRateLimiter rateLimiter;
	private final McpProperties properties;

	public McpProtocolService(
			McpToolService tools,
			McpRateLimiter rateLimiter,
			McpProperties properties) {
		this.mapper = new ObjectMapper().findAndRegisterModules();
		this.tools = tools;
		this.rateLimiter = rateLimiter;
		this.properties = properties;
	}

	public boolean originAllowed(String origin, String requestHost) {
		if (origin == null || origin.isBlank()) {
			return true;
		}
		String normalized = origin.trim();
		if (CHAT_ORIGINS.contains(normalized)) {
			return true;
		}
		String publicUrl = properties.publicUrl();
		if (publicUrl != null && normalized.equals(originOf(publicUrl))) {
			return true;
		}
		if (requestHost == null || requestHost.isBlank()) {
			return false;
		}
		try {
			URI uri = URI.create(normalized);
			String host = uri.getHost();
			if (host == null) {
				return false;
			}
			String expected = requestHost;
			int colon = expected.indexOf(':');
			if (colon > 0) {
				expected = expected.substring(0, colon);
			}
			return host.equalsIgnoreCase(expected);
		}
		catch (IllegalArgumentException ex) {
			return false;
		}
	}

	public boolean protocolAllowed(String version) {
		return version == null || version.isBlank() || PROTOCOL_VERSIONS.contains(version.trim());
	}

	public McpHttpResult handle(UserRole role, Integer userId, byte[] body) {
		rateLimiter.checkAndRecord(userId);
		if (body == null || body.length == 0 || body.length > MAX_BODY_BYTES) {
			return McpHttpResult.json(400, error(null, -32700, "Petición no válida"));
		}
		JsonNode root;
		try {
			root = mapper.readTree(body);
		}
		catch (Exception ex) {
			return McpHttpResult.json(400, error(null, -32700, "JSON no válido"));
		}
		if (root == null || !root.isObject()) {
			return McpHttpResult.json(400, error(null, -32600, "Se esperaba un mensaje JSON-RPC"));
		}
		String method = text(root.get("method"));
		JsonNode id = root.get("id");
		if (method == null) {
			if (id == null) {
				return McpHttpResult.empty(202);
			}
			return McpHttpResult.json(400, error(id, -32600, "Falta el método"));
		}
		if (id == null || id.isNull()) {
			return McpHttpResult.empty(202);
		}
		return switch (method) {
			case "initialize" -> McpHttpResult.json(200, initialize(role, id, root.get("params")));
			case "ping" -> McpHttpResult.json(200, result(id, mapper.createObjectNode()));
			case "tools/list" -> McpHttpResult.json(200, result(id, Map.of("tools", tools.toolsFor(role))));
			case "tools/call" -> McpHttpResult.json(200, callTool(role, userId, id, root.get("params")));
			default -> McpHttpResult.json(200, error(id, -32601, "Método no disponible"));
		};
	}

	private ObjectNode initialize(UserRole role, JsonNode id, JsonNode params) {
		String requested = params == null ? null : text(params.get("protocolVersion"));
		String version = requested != null && PROTOCOL_VERSIONS.contains(requested) ? requested : "2025-03-26";
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("protocolVersion", version);
		payload.put("capabilities", Map.of("tools", Map.of()));
		payload.put("serverInfo", Map.of("name", "oposiciones", "version", "0.1.0"));
		payload.put("instructions", tools.instructionsFor(role));
		return result(id, payload);
	}

	private ObjectNode callTool(UserRole role, Integer userId, JsonNode id, JsonNode params) {
		if (params == null || !params.isObject()) {
			return error(id, -32602, "Faltan los parámetros de la herramienta");
		}
		String name = text(params.get("name"));
		if (name == null) {
			return error(id, -32602, "Falta el nombre de la herramienta");
		}
		try {
			Object value = tools.call(role, userId, name, params.get("arguments"));
			String text = mapper.writeValueAsString(value);
			Map<String, Object> toolResult = new LinkedHashMap<>();
			toolResult.put("content", List.of(Map.of("type", "text", "text", text)));
			toolResult.put("isError", false);
			return result(id, toolResult);
		}
		catch (McpUnknownToolException ex) {
			return error(id, -32602, ex.getMessage());
		}
		catch (RuntimeException ex) {
			String message = safeMessage(ex);
			Map<String, Object> toolResult = new LinkedHashMap<>();
			toolResult.put("content", List.of(Map.of("type", "text", "text", message)));
			toolResult.put("isError", true);
			return result(id, toolResult);
		}
		catch (Exception ex) {
			Map<String, Object> toolResult = new LinkedHashMap<>();
			toolResult.put("content", List.of(Map.of("type", "text", "text", "No se pudo completar la operación")));
			toolResult.put("isError", true);
			return result(id, toolResult);
		}
	}

	private static String safeMessage(RuntimeException ex) {
		String message = ex.getMessage();
		if (message == null || message.isBlank() || message.length() > 180 || message.contains("Exception")) {
			return "No se pudo completar la operación";
		}
		return message;
	}

	private ObjectNode result(JsonNode id, Object payload) {
		ObjectNode node = mapper.createObjectNode();
		node.put("jsonrpc", "2.0");
		node.set("id", id);
		node.set("result", mapper.valueToTree(payload));
		return node;
	}

	private ObjectNode error(JsonNode id, int code, String message) {
		ObjectNode node = mapper.createObjectNode();
		node.put("jsonrpc", "2.0");
		if (id == null || id.isNull()) {
			node.putNull("id");
		}
		else {
			node.set("id", id);
		}
		ObjectNode error = node.putObject("error");
		error.put("code", code);
		error.put("message", message);
		return node;
	}

	private static String text(JsonNode node) {
		if (node == null || !node.isTextual()) {
			return null;
		}
		String value = node.asText();
		return value == null || value.isBlank() ? null : value;
	}

	private static String originOf(String publicUrl) {
		try {
			URI uri = URI.create(publicUrl);
			if (uri.getScheme() == null || uri.getHost() == null) {
				return "";
			}
			String origin = uri.getScheme().toLowerCase(Locale.ROOT) + "://" + uri.getHost().toLowerCase(Locale.ROOT);
			if (uri.getPort() > 0) {
				origin += ":" + uri.getPort();
			}
			return origin;
		}
		catch (IllegalArgumentException ex) {
			return "";
		}
	}

	public record McpHttpResult(int status, String contentType, byte[] body) {

		static McpHttpResult json(int status, ObjectNode body) {
			return new McpHttpResult(status, "application/json", body.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
		}

		static McpHttpResult empty(int status) {
			return new McpHttpResult(status, null, new byte[0]);
		}
	}
}
