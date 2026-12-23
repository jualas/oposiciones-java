package es.jualas.oposicionesjava.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.mcp")
public record McpProperties(String publicUrl) {

	public McpProperties {
		if (publicUrl != null) {
			publicUrl = publicUrl.trim().replaceAll("/+$", "");
			if (publicUrl.isEmpty()) {
				publicUrl = null;
			}
		}
	}
}
