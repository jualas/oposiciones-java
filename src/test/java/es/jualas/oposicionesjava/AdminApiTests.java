package es.jualas.oposicionesjava;

import static org.hamcrest.Matchers.hasItem;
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
class AdminApiTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void adminCreatesAndPatchesTracks() throws Exception {
		String token = login("admin@example.com", "DemoAdmin2024!");
		String slug = "track-" + UUID.randomUUID();
		MvcResult created = mvc.perform(post("/api/admin/exam-tracks")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"slug":"%s","title":"Itinerario admin"}
					""".formatted(slug)))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.slug").value(slug))
			.andExpect(jsonPath("$.administration_level").value("estatal"))
			.andExpect(jsonPath("$.is_published").value(false))
			.andReturn();
		Integer trackId = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

		mvc.perform(post("/api/admin/exam-tracks")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"slug":"%s","title":"Duplicado"}
					""".formatted(slug)))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value("Slug ya existente"));

		mvc.perform(patch("/api/admin/exam-tracks/" + trackId)
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"title":"Itinerario publicado","is_published":true,"administration_level":"local"}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.title").value("Itinerario publicado"))
			.andExpect(jsonPath("$.is_published").value(true))
			.andExpect(jsonPath("$.administration_level").value("local"))
			.andExpect(jsonPath("$.slug").value(slug));

		mvc.perform(patch("/api/admin/exam-tracks/999999")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"title":"No existe"}
					"""))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.detail").value("Itinerario no encontrado"));
	}

	@Test
	void adminGrantsListsAndRevokesEntitlements() throws Exception {
		String token = login("admin@example.com", "DemoAdmin2024!");
		String slug = "ent-" + UUID.randomUUID();
		MvcResult created = mvc.perform(post("/api/admin/exam-tracks")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"slug":"%s","title":"Para activar","is_published":true}
					""".formatted(slug)))
			.andExpect(status().isCreated())
			.andReturn();
		Integer trackId = JsonPath.read(created.getResponse().getContentAsString(), "$.id");
		Integer trainerId = jdbc.queryForObject(
			"SELECT id FROM users WHERE email = 'formador@example.com'", Integer.class);

		mvc.perform(post("/api/admin/entitlements")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"trainer_email":"formador@example.com","track_id":%d}
					""".formatted(trackId)))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.trainer_id").value(trainerId))
			.andExpect(jsonPath("$.track_id").value(trackId))
			.andExpect(jsonPath("$.granted_at").isString());

		mvc.perform(post("/api/admin/entitlements")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"trainer_email":"formador@example.com","track_id":%d}
					""".formatted(trackId)))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value("Ya estaba activado"));

		mvc.perform(get("/api/admin/entitlements").header("Authorization", "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].track_slug", hasItem(slug)))
			.andExpect(jsonPath("$[*].trainer_email", hasItem("formador@example.com")));

		mvc.perform(post("/api/admin/entitlements")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"trainer_email":"opositor@example.com","track_id":%d}
					""".formatted(trackId)))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.detail").value("Formador no encontrado con ese email"));

		mvc.perform(delete("/api/admin/entitlements")
				.param("trainer_id", trainerId.toString())
				.param("track_id", trackId.toString())
				.header("Authorization", "Bearer " + token))
			.andExpect(status().isNoContent());

		mvc.perform(delete("/api/admin/entitlements")
				.param("trainer_id", trainerId.toString())
				.param("track_id", trackId.toString())
				.header("Authorization", "Bearer " + token))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.detail").value("Entitlement no encontrado"));
	}

	@Test
	void adminSeesAllGroupsAndSetsConvocatoria() throws Exception {
		String token = login("admin@example.com", "DemoAdmin2024!");
		mvc.perform(get("/api/admin/trainer-stats").header("Authorization", "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].group_name", hasItem("Grupo demo Constitución")))
			.andExpect(jsonPath("$[*].owner_email", hasItem("formador@example.com")));

		Integer opositorId = jdbc.queryForObject(
			"SELECT id FROM users WHERE email = 'opositor@example.com'", Integer.class);
		mvc.perform(patch("/api/admin/users/" + opositorId + "/convocatoria")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"convocatoria_id":"ADMIN-DEMO"}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.convocatoria_id").value("ADMIN-DEMO"))
			.andExpect(jsonPath("$.email").value("opositor@example.com"));

		Integer formadorId = jdbc.queryForObject(
			"SELECT id FROM users WHERE email = 'formador@example.com'", Integer.class);
		mvc.perform(patch("/api/admin/users/" + formadorId + "/convocatoria")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"convocatoria_id":"NO"}
					"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("La convocatoria solo aplica a opositores"));

		mvc.perform(patch("/api/admin/users/999999/convocatoria")
				.header("Authorization", "Bearer " + token)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"convocatoria_id":"NO"}
					"""))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.detail").value("Usuario no encontrado"));
	}

	@Test
	void nonAdminCannotUseAdminRoutes() throws Exception {
		String formador = login("formador@example.com", "DemoFormador2024!");
		mvc.perform(get("/api/admin/entitlements").header("Authorization", "Bearer " + formador))
			.andExpect(status().isForbidden());
		mvc.perform(get("/api/admin/trainer-stats").header("Authorization", "Bearer " + formador))
			.andExpect(status().isForbidden());

		String opositor = login("opositor@example.com", "DemoOpositor2024!");
		mvc.perform(post("/api/admin/exam-tracks")
				.header("Authorization", "Bearer " + opositor)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"slug":"nope","title":"No"}
					"""))
			.andExpect(status().isForbidden());

		mvc.perform(get("/api/admin/entitlements")).andExpect(status().isUnauthorized());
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
