package es.jualas.oposicionesjava;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
class TrainerApiTests {

	private static final String FORMADOR_HASH = "$2b$12$BZX8bXG4DaUo1UxAhlESA.ImluOaoE2Es3vYATr9tVsuFc6Z0sf6W";

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void trainerCreatesGroupMembersAndSeesOnlyOwnGroups() throws Exception {
		String token = login("formador@example.com", "DemoFormador2024!");
		Integer trackId = jdbc.queryForObject(
			"SELECT id FROM exam_tracks WHERE slug = 'constitucion-tronco-comun'", Integer.class);
		String name = "Grupo F4 " + UUID.randomUUID();

		MvcResult created = mvc.perform(post("/api/groups")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"name":"%s","track_id":%d}
					""".formatted(name, trackId)))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.name").value(name))
			.andExpect(jsonPath("$.syllabus_label").value("Constitución — tronco común"))
			.andExpect(jsonPath("$.track_id").value(trackId))
			.andExpect(jsonPath("$.owner_id").isNumber())
			.andReturn();
		Integer groupId = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

		mvc.perform(get("/api/groups").header("Authorization", "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].name", hasItem(name)))
			.andExpect(jsonPath("$[*].name", hasItem("Grupo demo Constitución")));

		mvc.perform(patch("/api/groups/" + groupId)
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"description":"Descripción demo"}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.description").value("Descripción demo"))
			.andExpect(jsonPath("$.name").value(name));

		String email = "alumno-" + UUID.randomUUID() + "@example.com";
		mvc.perform(post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"email":"%s","password":"DemoNueva2024!","full_name":"Alumno demo"}
					""".formatted(email)))
			.andExpect(status().isCreated());

		mvc.perform(post("/api/groups/" + groupId + "/members")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"user_email":"%s"}
					""".formatted(email)))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.user_email").value(email))
			.andExpect(jsonPath("$.group_id").value(groupId));

		mvc.perform(post("/api/groups/" + groupId + "/members")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"user_email":"%s"}
					""".formatted(email)))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value("Ya es miembro"));

		mvc.perform(get("/api/groups/" + groupId + "/members").header("Authorization", "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].user_email").value(email));

		mvc.perform(post("/api/groups/" + groupId + "/members")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"user_email":"nadie@example.com"}
					"""))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.detail").value("El usuario debe registrarse primero"));

		mvc.perform(post("/api/groups/" + groupId + "/members")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"user_email":"admin@example.com"}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("Solo se añaden opositores al grupo"));
	}

	@Test
	void foreignTrainerCannotTouchAnotherGroup() throws Exception {
		String otherEmail = "formador-" + UUID.randomUUID() + "@example.com";
		jdbc.update("""
			INSERT INTO users (email, hashed_password, role, full_name, is_active, created_at)
			VALUES (?, ?, 'formador', 'Otro formador', true, NOW())
			""", otherEmail, FORMADOR_HASH);
		Integer foreignGroup = jdbc.queryForObject("""
			INSERT INTO groups (name, description, syllabus_label, owner_id, created_at)
			SELECT 'Grupo ajeno', 'otro', 'Constitución — tronco común', id, NOW()
			FROM users WHERE email = ?
			RETURNING id
			""", Integer.class, otherEmail);

		String token = login("formador@example.com", "DemoFormador2024!");
		mvc.perform(get("/api/groups").header("Authorization", "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].name", not(hasItem("Grupo ajeno"))));

		mvc.perform(patch("/api/groups/" + foreignGroup)
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"name":"Intruso"}
					"""))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.detail").value("Grupo no encontrado"));

		mvc.perform(get("/api/groups/" + foreignGroup + "/members").header("Authorization", "Bearer " + token))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.detail").value("Grupo no encontrado"));

		mvc.perform(get("/api/groups/" + foreignGroup + "/syllabi").header("Authorization", "Bearer " + token))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.detail").value("Grupo no encontrado"));

		String otherToken = login(otherEmail, "DemoFormador2024!");
		mvc.perform(get("/api/dashboard/trainer-summary").header("Authorization", "Bearer " + otherToken))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].group_name", hasItem("Grupo ajeno")))
			.andExpect(jsonPath("$[*].group_name", not(hasItem("Grupo demo Constitución"))));
	}

	@Test
	void trainerManagesSyllabusCalendarAndQuestions() throws Exception {
		String token = login("formador@example.com", "DemoFormador2024!");
		Integer trackId = jdbc.queryForObject(
			"SELECT id FROM exam_tracks WHERE slug = 'constitucion-tronco-comun'", Integer.class);
		String groupName = "Temario F4 " + UUID.randomUUID();
		MvcResult group = mvc.perform(post("/api/groups")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"name":"%s","track_id":%d}
					""".formatted(groupName, trackId)))
			.andExpect(status().isCreated())
			.andReturn();
		Integer groupId = JsonPath.read(group.getResponse().getContentAsString(), "$.id");

		MvcResult syllabus = mvc.perform(post("/api/groups/" + groupId + "/syllabi")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"title":"Bloque F4","track_id":%d}
					""".formatted(trackId)))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.title").value("Bloque F4"))
			.andExpect(jsonPath("$.group_id").value(groupId))
			.andReturn();
		Integer syllabusId = JsonPath.read(syllabus.getResponse().getContentAsString(), "$.id");

		mvc.perform(patch("/api/syllabi/" + syllabusId)
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"title":"Bloque F4 revisado"}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.title").value("Bloque F4 revisado"));

		MvcResult item = mvc.perform(post("/api/syllabi/" + syllabusId + "/items")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"title":"Artículo 1","body":"España","sort_order":1}
					"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.syllabus_id").value(syllabusId))
			.andReturn();
		Integer itemId = JsonPath.read(item.getResponse().getContentAsString(), "$.id");

		mvc.perform(get("/api/syllabi/" + syllabusId + "/items").header("Authorization", "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].title").value("Artículo 1"));

		mvc.perform(patch("/api/syllabus-items/" + itemId)
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"title":"Artículo 1 CE"}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.title").value("Artículo 1 CE"));

		mvc.perform(post("/api/syllabus-items/" + itemId + "/schedule")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"opens_at":"2020-01-01T00:00:00Z"}
					"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").isNumber());

		String email = "visible-" + UUID.randomUUID() + "@example.com";
		mvc.perform(post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"email":"%s","password":"DemoNueva2024!"}
					""".formatted(email)))
			.andExpect(status().isCreated());
		mvc.perform(post("/api/groups/" + groupId + "/members")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"user_email":"%s"}
					""".formatted(email)))
			.andExpect(status().isCreated());
		String student = login(email, "DemoNueva2024!");
		mvc.perform(get("/api/groups/" + groupId + "/syllabus-visible").header("Authorization", "Bearer " + student))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].items[0].title").value("Artículo 1 CE"));

		mvc.perform(get("/api/questions").header("Authorization", "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].correct_index").isNumber());

		mvc.perform(post("/api/questions")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"text":"Pregunta F4","options":["A","B"],"correct_index":1,"article_ref":"Art. 1","group_id":%d,"track_id":%d}
					""".formatted(groupId, trackId)))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.correct_index").value(1))
			.andExpect(jsonPath("$.source").value("imported"))
			.andExpect(jsonPath("$.pending_review").value(false))
			.andExpect(jsonPath("$.group_id").value(groupId));

		mvc.perform(post("/api/questions")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"text":"Fuera","options":["A","B"],"correct_index":4}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("correct_index fuera de rango"));

		mvc.perform(delete("/api/syllabus-items/" + itemId).header("Authorization", "Bearer " + token))
			.andExpect(status().isNoContent());
		mvc.perform(get("/api/syllabi/" + syllabusId + "/items").header("Authorization", "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void trainerSummaryAggregatesOwnMembers() throws Exception {
		String token = login("opositor@example.com", "DemoOpositor2024!");
		Integer questionId = jdbc.queryForObject(
			"""
			SELECT id FROM questions
			WHERE pending_review = false AND article_ref IS NOT NULL
			ORDER BY id
			LIMIT 1
			""",
			Integer.class);
		Integer correct = jdbc.queryForObject(
			"SELECT correct_index FROM questions WHERE id = ?", Integer.class, questionId);
		int wrong = correct == 0 ? 1 : 0;
		mvc.perform(post("/api/attempts")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"question_id":%d,"selected_index":%d}
					""".formatted(questionId, wrong)))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.is_correct").value(false));

		String trainer = login("formador@example.com", "DemoFormador2024!");
		mvc.perform(get("/api/dashboard/trainer-summary").header("Authorization", "Bearer " + trainer))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[?(@.group_name=='Grupo demo Constitución')].members[0].email")
				.value(hasItem("opositor@example.com")))
			.andExpect(jsonPath("$[?(@.group_name=='Grupo demo Constitución')].members[0].attempts_total")
				.value(hasItem(org.hamcrest.Matchers.greaterThanOrEqualTo(1))))
			.andExpect(jsonPath("$[?(@.group_name=='Grupo demo Constitución')].weak_articles[0][0]").isNotEmpty());
	}

	@Test
	void unpublishedOrForeignTrackIsRejected() throws Exception {
		String token = login("formador@example.com", "DemoFormador2024!");
		jdbc.update("""
			INSERT INTO exam_tracks (slug, title, administration_level, is_published, created_at)
			VALUES (?, 'Itinerario oculto', 'estatal', false, NOW())
			""", "oculto-" + UUID.randomUUID());
		Integer hidden = jdbc.queryForObject(
			"SELECT id FROM exam_tracks WHERE title = 'Itinerario oculto' ORDER BY id DESC LIMIT 1",
			Integer.class);
		mvc.perform(post("/api/groups")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"name":"Sin permiso","track_id":%d}
					""".formatted(hidden)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("Itinerario no publicado o no activado para su cuenta"));
	}

	@Test
	void opositorAndAdminCannotUseTrainerRoutes() throws Exception {
		String opositor = login("opositor@example.com", "DemoOpositor2024!");
		mvc.perform(get("/api/groups").header("Authorization", "Bearer " + opositor))
			.andExpect(status().isForbidden());
		mvc.perform(get("/api/questions").header("Authorization", "Bearer " + opositor))
			.andExpect(status().isForbidden());
		mvc.perform(get("/api/dashboard/trainer-summary").header("Authorization", "Bearer " + opositor))
			.andExpect(status().isForbidden());
		mvc.perform(get("/api/questions/practice").param("track_id", demoTrack()).header("Authorization", "Bearer " + opositor))
			.andExpect(status().isOk());

		String admin = login("admin@example.com", "DemoAdmin2024!");
		mvc.perform(get("/api/groups").header("Authorization", "Bearer " + admin))
			.andExpect(status().isForbidden());
		mvc.perform(post("/api/questions")
				.header("Authorization", "Bearer " + admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"text":"Admin","options":["A","B"],"correct_index":0}
					"""))
			.andExpect(status().isForbidden());
	}

	@Test
	void trainerRoutesRequireAuthentication() throws Exception {
		mvc.perform(get("/api/groups")).andExpect(status().isUnauthorized());
		mvc.perform(get("/api/dashboard/trainer-summary")).andExpect(status().isUnauthorized());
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
