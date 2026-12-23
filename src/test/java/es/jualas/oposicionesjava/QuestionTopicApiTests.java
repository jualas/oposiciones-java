package es.jualas.oposicionesjava;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class QuestionTopicApiTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	private final ObjectMapper mapper = new ObjectMapper();

	@Test
	void adminAddsTopicsToALoadedPackageWithoutTouchingTheOnesAlreadySet() throws Exception {
		String admin = login("admin@example.com", "DemoAdmin2024!");
		Integer track = importWithoutTopic(admin, "temas-cargados");

		topics(admin, "temas-cargados", """
			{"topics":{"demo-oficial-1":"demo-tema-2","demo-generada-1":"demo-tema-1"}}
			""")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.track_id").value(track))
			.andExpect(jsonPath("$.updated").value(1))
			.andExpect(jsonPath("$.kept").value(1));

		assertEquals("demo-tema-2", topicOf("temas-cargados", "demo-oficial-1"));
		assertEquals("demo-tema-2", topicOf("temas-cargados", "demo-generada-1"));
	}

	@Test
	void anInvalidTopicFileChangesNothing() throws Exception {
		String admin = login("admin@example.com", "DemoAdmin2024!");
		importWithoutTopic(admin, "temas-invalidos");

		topics(admin, "temas-invalidos", """
			{"topics":{"demo-oficial-1":"no-existe"}}
			""").andExpect(status().isUnprocessableEntity());
		topics(admin, "temas-invalidos", """
			{"topics":{"demo-oficial-1":"demo-tema-1","otra":"demo-tema-1"}}
			""").andExpect(status().isUnprocessableEntity());
		topics(admin, "temas-invalidos", "{\"topics\":{}}").andExpect(status().isUnprocessableEntity());
		topics(admin, "temas-invalidos", "{\"topics\":{\"demo-oficial-1\":null}}")
			.andExpect(status().isUnprocessableEntity());
		topics(admin, "no-cargado", """
			{"topics":{"demo-oficial-1":"demo-tema-1"}}
			""").andExpect(status().isNotFound());
		topics(login("formador@example.com", "DemoFormador2024!"), "temas-invalidos", """
			{"topics":{"demo-oficial-1":"demo-tema-1"}}
			""").andExpect(status().isForbidden());

		assertNull(topicOf("temas-invalidos", "demo-oficial-1"));
	}

	@Test
	void practiceCanBeLimitedToOneTopic() throws Exception {
		String admin = login("admin@example.com", "DemoAdmin2024!");
		String track = importWithoutTopic(admin, "temas-practica").toString();
		topics(admin, "temas-practica", "{\"topics\":{\"demo-oficial-1\":\"demo-tema-1\"}}")
			.andExpect(status().isOk());

		as(admin, get("/api/exam-tracks/" + track + "/topics"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(2))
			.andExpect(jsonPath("$[0].uid").value("demo-tema-1"))
			.andExpect(jsonPath("$[0].practice_questions").value(1))
			.andExpect(jsonPath("$[1].practice_questions").value(0));
		as(admin, get("/api/questions/practice").param("track_id", track).param("syllabus_uid", "demo-tema-1"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(1));
		// La del segundo tema sigue pendiente: no sale.
		as(admin, get("/api/questions/practice").param("track_id", track).param("syllabus_uid", "demo-tema-2"))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(0));
		as(admin, get("/api/questions/practice").param("syllabus_uid", "demo-tema-1"))
			.andExpect(status().isUnprocessableEntity());
	}

	@Test
	void topicsAreOnlyListedForVisibleTracks() throws Exception {
		String admin = login("admin@example.com", "DemoAdmin2024!");
		Integer track = importWithoutTopic(admin, "temas-ajenos");

		as(login("opositor@example.com", "DemoOpositor2024!"), get("/api/exam-tracks/" + track + "/topics"))
			.andExpect(status().isNotFound());
		mvc.perform(get("/api/exam-tracks/" + track + "/topics")).andExpect(status().isUnauthorized());
	}

	@Test
	void reviewerCorrectsOrRemovesTheTopic() throws Exception {
		String admin = login("admin@example.com", "DemoAdmin2024!");
		importWithoutTopic(admin, "temas-revision");
		Integer question = jdbc.queryForObject(
			"SELECT id FROM questions WHERE package_id = 'temas-revision' AND external_id = 'demo-oficial-1'",
			Integer.class);
		String path = "/api/questions/" + question + "/topic";

		change(admin, path, "{\"syllabus_uid\":\"demo-tema-2\"}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.syllabus_uid").value("demo-tema-2"))
			.andExpect(jsonPath("$.syllabus_title").value("I.2 Tema ficticio de procedimiento"))
			.andExpect(jsonPath("$.pending_review").value(false));
		change(admin, path, "{\"syllabus_uid\":\"no-existe\"}").andExpect(status().isUnprocessableEntity());
		// Sin activación en ese itinerario, para el formador la pregunta no existe.
		change(login("formador@example.com", "DemoFormador2024!"), path, "{\"syllabus_uid\":\"demo-tema-1\"}")
			.andExpect(status().isNotFound());
		change(login("opositor@example.com", "DemoOpositor2024!"), path, "{\"syllabus_uid\":\"demo-tema-1\"}")
			.andExpect(status().isForbidden());
		assertEquals("demo-tema-2", topicOf("temas-revision", "demo-oficial-1"));

		change(admin, path, "{\"syllabus_uid\":null}")
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.syllabus_title").isEmpty());
		assertNull(topicOf("temas-revision", "demo-oficial-1"));
	}

	/** Carga el paquete de ejemplo con la pregunta oficial sin tema y devuelve su itinerario. */
	private Integer importWithoutTopic(String admin, String packageId) throws Exception {
		ObjectNode body = (ObjectNode) mapper.readTree(
			Files.readString(Path.of("contracts/examples/paquete-contenido.ejemplo.json")));
		body.put("package_id", packageId);
		((ObjectNode) body.get("opposition")).put("slug", "cuerpo-" + packageId);
		((ObjectNode) body.withArray("questions").get(0)).putNull("syllabus_uid");
		String response = as(admin, post("/api/admin/content-packages")
				.contentType(MediaType.APPLICATION_JSON)
				.content(mapper.writeValueAsString(body)))
			.andExpect(status().isCreated())
			.andReturn().getResponse().getContentAsString();
		return JsonPath.read(response, "$.track_id");
	}

	private String topicOf(String packageId, String externalId) {
		return jdbc.queryForObject(
			"SELECT syllabus_uid FROM questions WHERE package_id = ? AND external_id = ?",
			String.class, packageId, externalId);
	}

	private ResultActions topics(String token, String packageId, String body) throws Exception {
		return as(token, post("/api/admin/content-packages/" + packageId + "/topics")
			.contentType(MediaType.APPLICATION_JSON)
			.content(body));
	}

	private ResultActions change(String token, String path, String body) throws Exception {
		return as(token, patch(path).contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private ResultActions as(String token, MockHttpServletRequestBuilder request) throws Exception {
		return mvc.perform(request.header("Authorization", "Bearer " + token));
	}

	private String login(String email, String password) throws Exception {
		String response = mvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"email":"%s","password":"%s"}
					""".formatted(email, password)))
			.andExpect(status().isOk())
			.andReturn().getResponse().getContentAsString();
		return JsonPath.read(response, "$.access_token");
	}
}
