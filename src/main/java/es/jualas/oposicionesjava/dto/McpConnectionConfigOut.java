package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record McpConnectionConfigOut(
		String surface,
		@JsonProperty("public_base_url") String publicBaseUrl,
		@JsonProperty("endpoint_url") String endpointUrl,
		@JsonProperty("oauth_supported") boolean oauthSupported,
		@JsonProperty("endpoint_ready") boolean endpointReady,
		@JsonProperty("auth_method") String authMethod) {

	public static McpConnectionConfigOut forSurface(String surface, String publicBaseUrl) {
		boolean ready = publicBaseUrl != null && !publicBaseUrl.isBlank();
		String endpoint = ready ? publicBaseUrl + "/mcp/" + surface : null;
		return new McpConnectionConfigOut(surface, ready ? publicBaseUrl : null, endpoint, false, ready, "bearer_token");
	}
}
