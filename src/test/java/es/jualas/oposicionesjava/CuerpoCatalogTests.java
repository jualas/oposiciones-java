package es.jualas.oposicionesjava;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class CuerpoCatalogTests {

	@Autowired
	MockMvc mvc;

	@Test
	void adminListsAndPreparesOnce() throws Exception {
		String admin = login("admin@example.com", "DemoAdmin2024!");
		String opositor = login("opositor@example.com", "DemoOpositor2024!");
		mvc.perform(get("/api/admin/cuerpos").header("Authorization", "Bearer " + opositor))
			.andExpect(status().isForbidden());

		MvcResult listed = mvc.perform(get("/api/admin/cuerpos").header("Authorization", "Bearer " + admin))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.cuerpos").isArray())
			.andExpect(jsonPath("$.total").isNumber())
			.andReturn();
		int total = JsonPath.read(listed.getResponse().getContentAsString(), "$.total");
		org.junit.jupiter.api.Assertions.assertTrue(total > 0);

		String preparable = firstId(true);
		String blocked = firstId(false);
		mvc.perform(post("/api/admin/cuerpos/" + preparable + "/preparar").header("Authorization", "Bearer " + admin))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.track.is_published").value(false));
		mvc.perform(post("/api/admin/cuerpos/" + preparable + "/preparar").header("Authorization", "Bearer " + admin))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.created").value(false));
		mvc.perform(post("/api/admin/cuerpos/" + blocked + "/preparar").header("Authorization", "Bearer " + admin))
			.andExpect(status().isBadRequest());
		mvc.perform(post("/api/admin/cuerpos/no-existe/preparar").header("Authorization", "Bearer " + admin))
			.andExpect(status().isNotFound());
	}

	private String login(String email, String password) throws Exception {
		MvcResult result = mvc.perform(post("/api/auth/login")
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"email":"%s","password":"%s"}
				""".formatted(email, password)))
			.andExpect(status().isOk())
			.andReturn();
		return JsonPath.read(result.getResponse().getContentAsString(), "$.access_token");
	}

	private static String firstId(boolean preparable) throws Exception {
		ObjectMapper mapper = new ObjectMapper();
		try (var in = new ClassPathResource("catalog/cuerpos_catalogo.json").getInputStream()) {
			JsonNode root = mapper.readTree(new String(in.readAllBytes(), StandardCharsets.UTF_8));
			for (JsonNode item : root.path("cuerpos")) {
				boolean flag = !item.has("preparable") || item.path("preparable").asBoolean(true);
				if (flag == preparable) {
					return item.path("id").asText();
				}
			}
		}
		throw new AssertionError("No hay cuerpo con preparable=" + preparable);
	}
}
