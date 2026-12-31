package es.jualas.oposicionesjava;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class McpSurfaceTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void surfacesRequireMatchingPersonalTokenAndHideAnswerKeysFromOpositor() throws Exception {
		mvc.perform(post("/mcp/opositor")
				.contentType(MediaType.APPLICATION_JSON)
				.content(initialize()))
			.andExpect(status().isUnauthorized());

		String opositorJwt = login("opositor@example.com", "DemoOpositor2024!");
		String trainerJwt = login("formador@example.com", "DemoFormador2024!");
		String opositorToken = createToken(opositorJwt, "Tutor de estudio");
		String trainerToken = createToken(trainerJwt, "Asistente formador");

		mvc.perform(post("/mcp/opositor")
				.header("Authorization", "Bearer " + opositorJwt)
				.contentType(MediaType.APPLICATION_JSON)
				.content(initialize()))
			.andExpect(status().isForbidden());

		mvc.perform(post("/mcp/opositor")
				.header("Authorization", "Bearer " + opositorToken)
				.header("Origin", "https://evil.example")
				.contentType(MediaType.APPLICATION_JSON)
				.content(initialize()))
			.andExpect(status().isForbidden());

		mvc.perform(post("/mcp/admin")
				.header("Authorization", "Bearer " + opositorToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content(initialize()))
			.andExpect(status().isForbidden());

		mvc.perform(post("/mcp/opositor")
				.header("Authorization", "Bearer " + trainerToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content(initialize()))
			.andExpect(status().isForbidden());

		mvc.perform(post("/mcp/opositor")
				.header("Authorization", "Bearer " + opositorToken)
				.header("Origin", "https://claude.ai")
				.contentType(MediaType.APPLICATION_JSON)
				.content(initialize()))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.result.serverInfo.name").value("oposiciones"))
			.andExpect(jsonPath("$.result.instructions", containsString("No reveles")));

		mvc.perform(post("/mcp/opositor")
				.header("Authorization", "Bearer " + opositorToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"jsonrpc":"2.0","id":2,"method":"tools/list"}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.result.tools[*].name", org.hamcrest.Matchers.hasItem("temario_abierto")))
			.andExpect(jsonPath("$.result.tools[*].name", org.hamcrest.Matchers.hasItem("mis_convocatorias")))
			.andExpect(jsonPath("$.result.tools[*].name", org.hamcrest.Matchers.hasItem("convocatorias_disponibles")))
			.andExpect(jsonPath("$.result.tools[*].name", not(org.hamcrest.Matchers.hasItem("preguntas_pendientes"))))
			.andExpect(jsonPath("$.result.tools[*].name", not(org.hamcrest.Matchers.hasItem("crear_convocatoria_borrador"))))
			.andExpect(content().string(not(containsString("correct_index"))));

		mvc.perform(post("/mcp/opositor")
				.header("Authorization", "Bearer " + opositorToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"jsonrpc":"2.0","id":21,"method":"tools/call","params":{"name":"mis_convocatorias","arguments":{}}}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.result.isError").value(false));

		String adminJwt = login("admin@example.com", "DemoAdmin2024!");
		String adminToken = createToken(adminJwt, "Asistente admin");
		mvc.perform(post("/mcp/admin")
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"jsonrpc":"2.0","id":22,"method":"tools/list"}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.result.tools[*].name", org.hamcrest.Matchers.hasItem("convocatorias")))
			.andExpect(jsonPath("$.result.tools[*].name", org.hamcrest.Matchers.hasItem("crear_convocatoria_borrador")));

		mvc.perform(post("/mcp/admin")
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"jsonrpc":"2.0","id":23,"method":"tools/call","params":{"name":"convocatorias","arguments":{"include_unpublished":true}}}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.result.isError").value(false));

		MvcResult practice = mvc.perform(post("/mcp/opositor")
				.header("Authorization", "Bearer " + opositorToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"jsonrpc":"2.0","id":3,"method":"tools/call","params":{"name":"preguntas_de_practica","arguments":{"limit":2,"track_id":%d}}}
					""".formatted(demoTrack())))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.result.isError").value(false))
			.andReturn();
		String practiceBody = practice.getResponse().getContentAsString();
		assertThat(practiceBody).doesNotContain("correct_index");

		mvc.perform(post("/mcp/opositor")
				.header("Authorization", "Bearer " + opositorToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"jsonrpc":"2.0","id":4,"method":"tools/call","params":{"name":"mis_fallos","arguments":{}}}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(content().string(not(containsString("correct_index"))));

		mvc.perform(post("/mcp/formador")
				.header("Authorization", "Bearer " + trainerToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"jsonrpc":"2.0","id":5,"method":"tools/list"}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.result.tools[*].name", org.hamcrest.Matchers.hasItem("preguntas_pendientes")));

		mvc.perform(post("/mcp/formador")
				.header("Authorization", "Bearer " + trainerToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"jsonrpc":"2.0","id":6,"method":"tools/call","params":{"name":"preguntas_pendientes","arguments":{"pagina":1}}}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.result.isError").value(false))
			.andExpect(content().string(containsString("total")));
	}

	private Integer demoTrack() {
		return jdbc.queryForObject(
			"SELECT id FROM exam_tracks WHERE slug = 'constitucion-tronco-comun'", Integer.class);
	}

	private String createToken(String jwt, String name) throws Exception {
		MvcResult created = mvc.perform(post("/api/auth/api-tokens")
				.header("Authorization", "Bearer " + jwt)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"name":"%s","expires_in_days":7}
					""".formatted(name)))
			.andExpect(status().isCreated())
			.andReturn();
		return JsonPath.read(created.getResponse().getContentAsString(), "$.token");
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

	private static String initialize() {
		return """
			{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-03-26","capabilities":{},"clientInfo":{"name":"test","version":"0"}}}
			""";
	}
}
