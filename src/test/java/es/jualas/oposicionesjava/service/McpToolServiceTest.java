package es.jualas.oposicionesjava.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class McpToolServiceTest {

	@Test
	void splitsLongTopicsWithoutLosingText() {
		String body = "### Artículo\nTexto ficticio del artículo.\n".repeat(2000).stripTrailing();
		List<String> parts = McpToolService.splitBody(body);
		assertThat(parts).hasSizeGreaterThan(2)
			.allSatisfy(part -> assertThat(part.length()).isLessThanOrEqualTo(McpToolService.MAX_PART_CHARS + 1))
			.allSatisfy(part -> assertThat(part).startsWith("### "));
		assertThat(String.join("", parts).stripTrailing()).isEqualTo(body);
	}

	@Test
	void shortOrMissingBodyIsOnePart() {
		assertThat(McpToolService.splitBody("Tema corto")).containsExactly("Tema corto\n");
		assertThat(McpToolService.splitBody(null)).hasSize(1);
	}
}
