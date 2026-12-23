package es.jualas.oposicionesjava;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.util.UUID;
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
class PracticeApiTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void practiceDoesNotRevealCorrectIndex() throws Exception {
		String token = login("opositor@example.com", "DemoOpositor2024!");
		mvc.perform(get("/api/questions/practice").param("track_id", demoTrack()).param("limit", "50").header("Authorization", "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].id").isNumber())
			.andExpect(jsonPath("$[0].text").isString())
			.andExpect(jsonPath("$[0].options").isArray())
			.andExpect(jsonPath("$[0].article_ref").exists())
			.andExpect(jsonPath("$[0].correct_index").doesNotExist());
	}

	@Test
	void practiceWithoutTrackRefusesToMixOppositions() throws Exception {
		jdbc.update("""
			INSERT INTO exam_tracks (slug, title, administration_level, is_published, metadata, created_at)
			VALUES ('otra-oposicion-mezcla', 'Otra oposición', 'local', true, '{}'::jsonb, NOW())
			""");
		jdbc.update("""
			INSERT INTO questions (text, options, correct_index, source, exam_label, pending_review, track_id, created_at)
			SELECT 'Pregunta de otra oposición', '["A","B"]'::jsonb, 0, 'official', 'Demo libre 2024', false, id, NOW()
			FROM exam_tracks WHERE slug = 'otra-oposicion-mezcla'
			""");
		Integer other = jdbc.queryForObject(
			"SELECT id FROM exam_tracks WHERE slug = 'otra-oposicion-mezcla'", Integer.class);
		String token = login("opositor@example.com", "DemoOpositor2024!");

		mvc.perform(get("/api/questions/practice").header("Authorization", "Bearer " + token))
			.andExpect(status().isUnprocessableEntity())
			.andExpect(jsonPath("$.detail").value("Elige una oposición para practicar"));
		mvc.perform(get("/api/questions/practice")
				.param("track_id", other.toString())
				.header("Authorization", "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].source").value("official"))
			.andExpect(jsonPath("$[0].exam_label").value("Demo libre 2024"));
	}

	@Test
	void practiceLimitIsValidated() throws Exception {
		String token = login("opositor@example.com", "DemoOpositor2024!");
		mvc.perform(get("/api/questions/practice").param("limit", "0").header("Authorization", "Bearer " + token))
			.andExpect(status().isUnprocessableEntity())
			.andExpect(jsonPath("$.detail").exists());
		mvc.perform(get("/api/questions/practice").param("track_id", demoTrack()).param("limit", "2").header("Authorization", "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(2));
	}

	@Test
	void pendingReviewQuestionCannotBeAttempted() throws Exception {
		jdbc.update("""
			INSERT INTO questions (text, options, correct_index, article_ref, source, pending_review, created_at)
			VALUES ('Pregunta oculta demo', '["A","B"]'::jsonb, 1, 'Art. 10', 'imported', true, NOW())
			""");
		Integer questionId = jdbc.queryForObject(
			"SELECT id FROM questions WHERE text = 'Pregunta oculta demo'", Integer.class);
		String token = login("opositor@example.com", "DemoOpositor2024!");
		mvc.perform(post("/api/attempts")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"question_id":%d,"selected_index":0}
					""".formatted(questionId)))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.detail").value("Pregunta no encontrada"))
			.andExpect(jsonPath("$.correct_index").doesNotExist());
	}

	@Test
	void pendingReviewQuestionsStayOutOfPractice() throws Exception {
		jdbc.update("""
			INSERT INTO questions (text, options, correct_index, article_ref, source, pending_review, track_id, created_at)
			SELECT 'Pregunta pendiente demo', '["A","B"]'::jsonb, 0, 'Art. 9', 'imported', true, id, NOW()
			FROM exam_tracks WHERE slug = 'constitucion-tronco-comun'
			""");
		String token = login("opositor@example.com", "DemoOpositor2024!");
		mvc.perform(get("/api/questions/practice").param("track_id", demoTrack()).param("limit", "50").header("Authorization", "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].text", not(hasItem("Pregunta pendiente demo"))));
	}

	@Test
	void submitCorrectAndListOnlyOwnAttempts() throws Exception {
		String token = login("opositor@example.com", "DemoOpositor2024!");
		mvc.perform(patch("/api/auth/me/convocatoria")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"convocatoria_id":"DEMO-2026"}
					"""))
			.andExpect(status().isOk());

		MvcResult practice = mvc.perform(get("/api/questions/practice").param("track_id", demoTrack())
				.param("limit", "1")
				.header("Authorization", "Bearer " + token))
			.andExpect(status().isOk())
			.andReturn();
		Integer questionId = JsonPath.read(practice.getResponse().getContentAsString(), "$[0].id");
		Integer correct = jdbc.queryForObject(
			"SELECT correct_index FROM questions WHERE id = ?", Integer.class, questionId);

		MvcResult submitted = mvc.perform(post("/api/attempts")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"question_id":%d,"selected_index":%d}
					""".formatted(questionId, correct)))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.is_correct").value(true))
			.andExpect(jsonPath("$.correct_index").value(correct))
			.andExpect(jsonPath("$.convocatoria_id").value("DEMO-2026"))
			.andReturn();
		Integer attemptId = JsonPath.read(submitted.getResponse().getContentAsString(), "$.id");

		mvc.perform(get("/api/attempts/mine").header("Authorization", "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].id").value(attemptId));

		String otherEmail = "otro-" + UUID.randomUUID() + "@example.com";
		mvc.perform(post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"email":"%s","password":"DemoNueva2024!","full_name":"Otro demo"}
					""".formatted(otherEmail)))
			.andExpect(status().isCreated());
		String otherToken = login(otherEmail, "DemoNueva2024!");
		mvc.perform(get("/api/attempts/mine").header("Authorization", "Bearer " + otherToken))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void invalidAttemptIsRejected() throws Exception {
		String token = login("opositor@example.com", "DemoOpositor2024!");
		mvc.perform(post("/api/attempts")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"question_id":999999,"selected_index":0}
					"""))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.detail").value("Pregunta no encontrada"));

		Integer questionId = jdbc.queryForObject("SELECT id FROM questions ORDER BY id LIMIT 1", Integer.class);
		mvc.perform(post("/api/attempts")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"question_id":%d,"selected_index":9}
					""".formatted(questionId)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("Índice inválido"));

		mvc.perform(post("/api/attempts")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"question_id":%d,"selected_index":-1}
					""".formatted(questionId)))
			.andExpect(status().isUnprocessableEntity());
	}

	@Test
	void memberSeesOpenedSyllabusAndTracks() throws Exception {
		Integer groupId = jdbc.queryForObject(
			"SELECT id FROM groups WHERE name = 'Grupo demo Constitución'", Integer.class);
		jdbc.update("DELETE FROM syllabus_item_schedules WHERE group_id = ?", groupId);
		jdbc.update("""
			INSERT INTO syllabus_item_schedules (syllabus_item_id, group_id, opens_at)
			SELECT i.id, s.group_id, NOW() - INTERVAL '1 day'
			FROM syllabus_items i
			JOIN syllabi s ON s.id = i.syllabus_id
			WHERE i.title = 'Título Preliminar' AND s.group_id = ?
			""", groupId);

		String token = login("opositor@example.com", "DemoOpositor2024!");
		mvc.perform(get("/api/me/member-groups").header("Authorization", "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].group_id").value(groupId))
			.andExpect(jsonPath("$[0].name").value("Grupo demo Constitución"))
			.andExpect(jsonPath("$[0].track_id").isNumber());

		mvc.perform(get("/api/groups/" + groupId + "/syllabus-visible").header("Authorization", "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].syllabus_title").value("Temario demo"))
			.andExpect(jsonPath("$[0].items[0].title").value("Título Preliminar"));

		mvc.perform(get("/api/exam-tracks").header("Authorization", "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].slug").value("constitucion-tronco-comun"))
			.andExpect(jsonPath("$[0].profile_metadata.mvp").value(true))
			.andExpect(jsonPath("$[0].is_published").value(true));

		mvc.perform(get("/api/groups/" + groupId + "/members").header("Authorization", "Bearer " + token))
			.andExpect(status().isForbidden());
	}

	@Test
	void syllabusVisibleRejectsAdminAndOutsiders() throws Exception {
		Integer groupId = jdbc.queryForObject(
			"SELECT id FROM groups WHERE name = 'Grupo demo Constitución'", Integer.class);
		String admin = login("admin@example.com", "DemoAdmin2024!");
		mvc.perform(get("/api/groups/" + groupId + "/syllabus-visible").header("Authorization", "Bearer " + admin))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.detail").value("Solo alumnos del grupo"));

		String email = "fuera-" + UUID.randomUUID() + "@example.com";
		mvc.perform(post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"email":"%s","password":"DemoNueva2024!"}
					""".formatted(email)))
			.andExpect(status().isCreated());
		String outsider = login(email, "DemoNueva2024!");
		mvc.perform(get("/api/groups/" + groupId + "/syllabus-visible").header("Authorization", "Bearer " + outsider))
			.andExpect(status().isForbidden())
			.andExpect(jsonPath("$.detail").value("No pertenece a este grupo"));
	}

	@Test
	void practiceRequiresAuthentication() throws Exception {
		mvc.perform(get("/api/questions/practice")).andExpect(status().isUnauthorized());
	}

	/** La práctica no mezcla oposiciones: otros tests dejan más bancos aprobados en la misma base. */
	private String demoTrack() {
		return String.valueOf(jdbc.queryForObject(
			"SELECT id FROM exam_tracks WHERE slug = 'constitucion-tronco-comun'", Integer.class));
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
