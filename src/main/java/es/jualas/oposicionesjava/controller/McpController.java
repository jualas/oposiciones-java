package es.jualas.oposicionesjava.controller;

import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.service.McpProtocolService;
import es.jualas.oposicionesjava.service.McpProtocolService.McpHttpResult;
import es.jualas.oposicionesjava.service.McpRateLimitedException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/mcp")
public class McpController {

	private final McpProtocolService protocol;

	public McpController(McpProtocolService protocol) {
		this.protocol = protocol;
	}

	@PostMapping("/{surface}")
	public ResponseEntity<byte[]> post(
			@PathVariable String surface,
			@AuthenticationPrincipal Jwt jwt,
			@RequestBody(required = false) byte[] body,
			HttpServletRequest request) {
		ResponseEntity<byte[]> denied = authorize(surface, jwt, request);
		if (denied != null) {
			return denied;
		}
		String version = request.getHeader("MCP-Protocol-Version");
		if (!protocol.protocolAllowed(version)) {
			return ResponseEntity.badRequest().build();
		}
		try {
			UserRole role = AuthenticatedUsers.activeRole(jwt);
			McpHttpResult result = protocol.handle(role, AuthenticatedUsers.uid(jwt), body);
			return toResponse(result);
		}
		catch (McpRateLimitedException ex) {
			return ResponseEntity.status(429).build();
		}
	}

	@GetMapping("/{surface}")
	public ResponseEntity<Void> get(
			@PathVariable String surface,
			@AuthenticationPrincipal Jwt jwt,
			HttpServletRequest request) {
		ResponseEntity<byte[]> denied = authorize(surface, jwt, request);
		if (denied != null) {
			return ResponseEntity.status(denied.getStatusCode()).build();
		}
		return ResponseEntity.status(405).build();
	}

	@DeleteMapping("/{surface}")
	public ResponseEntity<Void> delete(
			@PathVariable String surface,
			@AuthenticationPrincipal Jwt jwt,
			HttpServletRequest request) {
		ResponseEntity<byte[]> denied = authorize(surface, jwt, request);
		if (denied != null) {
			return ResponseEntity.status(denied.getStatusCode()).build();
		}
		return ResponseEntity.status(405).build();
	}

	private ResponseEntity<byte[]> authorize(String surface, Jwt jwt, HttpServletRequest request) {
		if (!protocol.originAllowed(request.getHeader(HttpHeaders.ORIGIN), request.getHeader(HttpHeaders.HOST))) {
			return ResponseEntity.status(403).build();
		}
		if (jwt == null || !AuthenticatedUsers.isApiToken(jwt)) {
			return ResponseEntity.status(403).build();
		}
		UserRole role = AuthenticatedUsers.activeRole(jwt);
		if (role == null || !surface.equals(surfaceFor(role))) {
			return ResponseEntity.status(403).build();
		}
		return null;
	}

	private static String surfaceFor(UserRole role) {
		return switch (role) {
			case administrador -> "admin";
			case formador -> "formador";
			case opositor -> "opositor";
		};
	}

	private static ResponseEntity<byte[]> toResponse(McpHttpResult result) {
		ResponseEntity.BodyBuilder builder = ResponseEntity.status(result.status());
		if (result.contentType() != null) {
			builder.contentType(MediaType.APPLICATION_JSON);
		}
		return builder.body(result.body());
	}
}
