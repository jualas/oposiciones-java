package es.jualas.oposicionesjava;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.jayway.jsonpath.JsonPath;
import java.nio.file.Files;
import java.nio.file.Path;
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
class ContentPackageImportTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	private final ObjectMapper mapper = new ObjectMapper();

	@Test
	void importIsIdempotentAndKeepsGeneratedQuestionsOutOfPractice() throws Exception {
		String admin = login("admin@example.com", "DemoAdmin2024!");
		ObjectNode body = (ObjectNode) mapper.readTree(example());
		body.put("package_id", "ejemplo-idempotente-2026");
		((ObjectNode) body.get("opposition")).put("slug", "cuerpo-idempotente");
		String payload = mapper.writeValueAsString(body);

		mvc.perform(post("/api/admin/content-packages")
				.header("Authorization", "Bearer " + admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content(payload))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.package_id").value("ejemplo-idempotente-2026"))
			.andExpect(jsonPath("$.already_imported").value(false))
			.andExpect(jsonPath("$.questions_created").value(2))
			.andExpect(jsonPath("$.syllabus_items").value(2));

		Integer questions = jdbc.queryForObject(
			"SELECT count(*) FROM questions WHERE package_id = 'ejemplo-idempotente-2026'", Integer.class);
		Integer tracks = jdbc.queryForObject(
			"SELECT count(*) FROM exam_tracks WHERE slug = 'cuerpo-idempotente'", Integer.class);

		mvc.perform(post("/api/admin/content-packages")
				.header("Authorization", "Bearer " + admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content(payload))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.already_imported").value(true))
			.andExpect(jsonPath("$.questions_created").value(0));

		Integer questionsAgain = jdbc.queryForObject(
			"SELECT count(*) FROM questions WHERE package_id = 'ejemplo-idempotente-2026'", Integer.class);
		Integer tracksAgain = jdbc.queryForObject(
			"SELECT count(*) FROM exam_tracks WHERE slug = 'cuerpo-idempotente'", Integer.class);
		org.junit.jupiter.api.Assertions.assertEquals(questions, questionsAgain);
		org.junit.jupiter.api.Assertions.assertEquals(1, tracks);
		org.junit.jupiter.api.Assertions.assertEquals(tracks, tracksAgain);

		Boolean generatedPending = jdbc.queryForObject(
			"""
			SELECT pending_review FROM questions
			WHERE package_id = 'ejemplo-idempotente-2026' AND external_id = 'demo-generada-1'
			""",
			Boolean.class);
		org.junit.jupiter.api.Assertions.assertEquals(Boolean.TRUE, generatedPending);

		String opositor = login("opositor@example.com", "DemoOpositor2024!");
		MvcResult listed = mvc.perform(get("/api/exam-tracks").header("Authorization", "Bearer " + admin))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].slug", hasItem("cuerpo-idempotente")))
			.andReturn();
		org.junit.jupiter.api.Assertions.assertTrue(listed.getResponse().getContentAsString().contains("Cuerpo de demostración"));

		Integer importedTrack = jdbc.queryForObject(
			"SELECT id FROM exam_tracks WHERE slug = 'cuerpo-idempotente'", Integer.class);
		mvc.perform(get("/api/questions/practice")
				.param("limit", "50")
				.param("track_id", importedTrack.toString()).header("Authorization", "Bearer " + opositor))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].text", not(hasItem(
				"Pregunta ficticia generada para revisión. ¿Qué estado debe tener al publicarse?"))));
	}

	@Test
	void rejectsCorrectIndexOutsideOptions() throws Exception {
		String admin = login("admin@example.com", "DemoAdmin2024!");
		ObjectNode body = (ObjectNode) mapper.readTree(example());
		body.put("package_id", "ejemplo-indice-fuera-2026");
		((ObjectNode) body.withArray("questions").get(0)).put("correct_index", 9);

		mvc.perform(post("/api/admin/content-packages")
				.header("Authorization", "Bearer " + admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content(mapper.writeValueAsString(body)))
			.andExpect(status().isUnprocessableEntity())
			.andExpect(jsonPath("$.detail").value("correct_index fuera de options"));
	}

	@Test
	void contextFieldsOfVersion11ReachTheReviewerButNotTheStudent() throws Exception {
		String admin = login("admin@example.com", "DemoAdmin2024!");
		ObjectNode body = (ObjectNode) mapper.readTree(example());
		body.put("schema_version", "1.1.0");
		body.put("package_id", "ejemplo-contexto-2026");
		((ObjectNode) body.get("opposition")).put("slug", "cuerpo-contexto");
		((ObjectNode) body.withArray("questions").get(0)).put("exam_label", "Demo libre 2024");
		((ObjectNode) body.withArray("questions").get(1))
			.put("source_quote", "Cita ficticia que justifica la respuesta")
			.put("explanation", "Explicación ficticia")
			.put("source_url", "https://example.com/fuente")
			.put("review_note", "Revisar primero");
		importPackage(admin, body).andExpect(status().isCreated());
		Integer track = jdbc.queryForObject(
			"SELECT id FROM exam_tracks WHERE slug = 'cuerpo-contexto'", Integer.class);

		mvc.perform(get("/api/questions/review-queue")
				.param("track_id", track.toString())
				.header("Authorization", "Bearer " + admin))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.total").value(1))
			.andExpect(jsonPath("$.items[0].source_quote").value("Cita ficticia que justifica la respuesta"))
			.andExpect(jsonPath("$.items[0].explanation").value("Explicación ficticia"))
			.andExpect(jsonPath("$.items[0].source_url").value("https://example.com/fuente"))
			.andExpect(jsonPath("$.items[0].review_note").value("Revisar primero"))
			.andExpect(jsonPath("$.items[0].syllabus_title").value("I.2 Tema ficticio de procedimiento"));

		String opositor = login("opositor@example.com", "DemoOpositor2024!");
		mvc.perform(get("/api/questions/practice")
				.param("track_id", track.toString())
				.header("Authorization", "Bearer " + opositor))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].exam_label").value("Demo libre 2024"))
			.andExpect(jsonPath("$[0].source_quote").doesNotExist())
			.andExpect(jsonPath("$[0].explanation").doesNotExist());
	}

	@Test
	void rejectsSourceUrlThatIsNotHttps() throws Exception {
		String admin = login("admin@example.com", "DemoAdmin2024!");
		ObjectNode body = (ObjectNode) mapper.readTree(example());
		body.put("schema_version", "1.1.0");
		body.put("package_id", "ejemplo-url-2026");
		((ObjectNode) body.withArray("questions").get(1)).put("source_url", "javascript:alert(1)");
		importPackage(admin, body).andExpect(status().isUnprocessableEntity());
	}

	@Test
	void rejectsMalformedJson() throws Exception {
		String admin = login("admin@example.com", "DemoAdmin2024!");
		mvc.perform(post("/api/admin/content-packages")
				.header("Authorization", "Bearer " + admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("{"))
			.andExpect(status().isUnprocessableEntity())
			.andExpect(jsonPath("$.detail").value("El paquete no es JSON válido"));
	}

	@Test
	void rejectsSamePackageIdWithDifferentContent() throws Exception {
		String admin = login("admin@example.com", "DemoAdmin2024!");
		ObjectNode body = (ObjectNode) mapper.readTree(example());
		body.put("package_id", "ejemplo-conflicto-2026");
		((ObjectNode) body.get("opposition")).put("slug", "cuerpo-conflicto");
		mvc.perform(post("/api/admin/content-packages")
				.header("Authorization", "Bearer " + admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content(mapper.writeValueAsString(body)))
			.andExpect(status().isCreated());

		body.put("published_at", "2026-12-21T00:00:00Z");
		mvc.perform(post("/api/admin/content-packages")
				.header("Authorization", "Bearer " + admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content(mapper.writeValueAsString(body)))
			.andExpect(status().isConflict());
	}

	@Test
	void onlyAdminCanImport() throws Exception {
		String payload = example();
		mvc.perform(post("/api/admin/content-packages")
				.contentType(MediaType.APPLICATION_JSON)
				.content(payload))
			.andExpect(status().isUnauthorized());

		String trainer = login("formador@example.com", "DemoFormador2024!");
		mvc.perform(post("/api/admin/content-packages")
				.header("Authorization", "Bearer " + trainer)
				.contentType(MediaType.APPLICATION_JSON)
				.content(payload))
			.andExpect(status().isForbidden());
	}

	private org.springframework.test.web.servlet.ResultActions importPackage(String token, ObjectNode body)
			throws Exception {
		return mvc.perform(post("/api/admin/content-packages")
			.header("Authorization", "Bearer " + token)
			.contentType(MediaType.APPLICATION_JSON)
			.content(mapper.writeValueAsString(body)));
	}

	private String example() throws Exception {
		return Files.readString(Path.of("contracts/examples/paquete-contenido.ejemplo.json"));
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
}
