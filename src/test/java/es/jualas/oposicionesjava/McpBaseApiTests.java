package es.jualas.oposicionesjava;

import static org.assertj.core.api.Assertions.assertThat;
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
class McpBaseApiTests {

	private static final String FORMADOR_HASH = "$2b$12$BZX8bXG4DaUo1UxAhlESA.ImluOaoE2Es3vYATr9tVsuFc6Z0sf6W";

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void reviewWorkflowEnforcesScopeAndVisibility() throws Exception {
		String trainer = login("formador@example.com", "DemoFormador2024!");
		String admin = login("admin@example.com", "DemoAdmin2024!");
		String opositor = login("opositor@example.com", "DemoOpositor2024!");

		Integer trackId = jdbc.queryForObject(
			"SELECT id FROM exam_tracks WHERE slug = 'constitucion-tronco-comun'", Integer.class);
		Integer demoGroupId = jdbc.queryForObject(
			"SELECT id FROM groups WHERE name = 'Grupo demo Constitución'", Integer.class);

		String uniqueText = "Pregunta pendiente revisión " + UUID.randomUUID();
		MvcResult created = mvc.perform(post("/api/questions")
				.header("Authorization", "Bearer " + trainer)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"text":"%s","options":["Opción A","Opción B"],"correct_index":0,"article_ref":"Art. 9 CE","source":"generated","pending_review":true,"group_id":%d,"track_id":%d}
					""".formatted(uniqueText, demoGroupId, trackId)))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.pending_review").value(true))
			.andReturn();
		Integer questionId = JsonPath.read(created.getResponse().getContentAsString(), "$.id");

		// Mientras está en pending_review no entra en práctica
		mvc.perform(get("/api/questions/practice").param("track_id", demoTrack()).param("limit", "50").header("Authorization", "Bearer " + opositor))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].id", not(hasItem(questionId))));

		// Filtro pending_review=true funciona para formador y admin
		mvc.perform(get("/api/questions").param("pending_review", "true").header("Authorization", "Bearer " + trainer))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].id", hasItem(questionId)));
		mvc.perform(get("/api/questions").param("pending_review", "true").header("Authorization", "Bearer " + admin))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].id", hasItem(questionId)));

		// Otro formador sin propiedad ni entitlement NO la ve ni puede revisarla (anti-IDOR -> 404)
		String otherEmail = "formador-idor-" + UUID.randomUUID() + "@example.com";
		jdbc.update("""
			INSERT INTO users (email, hashed_password, role, full_name, is_active, created_at)
			VALUES (?, ?, 'formador', 'Otro formador', true, NOW())
			""", otherEmail, FORMADOR_HASH);
		String otherTrainer = login(otherEmail, "DemoFormador2024!");

		mvc.perform(get("/api/questions").param("pending_review", "true").header("Authorization", "Bearer " + otherTrainer))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].id", not(hasItem(questionId))));
		mvc.perform(patch("/api/questions/" + questionId + "/review")
				.header("Authorization", "Bearer " + otherTrainer)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"pending_review":false}
					"""))
			.andExpect(status().isNotFound());

		// Opositor recibe 403
		mvc.perform(patch("/api/questions/" + questionId + "/review")
				.header("Authorization", "Bearer " + opositor)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"pending_review":false}
					"""))
			.andExpect(status().isForbidden());

		// Formador propietario aprueba -> sale de pending_review=true y ya es apta para práctica
		mvc.perform(patch("/api/questions/" + questionId + "/review")
				.header("Authorization", "Bearer " + trainer)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"pending_review":false}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.pending_review").value(false));

		mvc.perform(get("/api/questions").param("pending_review", "true").header("Authorization", "Bearer " + trainer))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[*].id", not(hasItem(questionId))));

		// Admin puede devolverla a revisión
		mvc.perform(patch("/api/questions/" + questionId + "/review")
				.header("Authorization", "Bearer " + admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"pending_review":true}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.pending_review").value(true));

		// Descartarla la saca de pendientes y de práctica, y nadie puede responderla
		mvc.perform(patch("/api/questions/" + questionId + "/review")
				.header("Authorization", "Bearer " + trainer)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"pending_review":false,"discarded":true}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.discarded").value(true))
			.andExpect(jsonPath("$.pending_review").value(true));
		mvc.perform(get("/api/questions/review-queue").param("size", "50").header("Authorization", "Bearer " + trainer))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.items[*].id", not(hasItem(questionId))));
		mvc.perform(get("/api/questions/review-queue")
				.param("status", "discarded")
				.header("Authorization", "Bearer " + trainer))
			.andExpect(jsonPath("$.items[*].id", hasItem(questionId)));
		mvc.perform(get("/api/questions").param("pending_review", "true").header("Authorization", "Bearer " + trainer))
			.andExpect(jsonPath("$[*].id", not(hasItem(questionId))));

		// Devolverla a revisión la recupera
		mvc.perform(patch("/api/questions/" + questionId + "/review")
				.header("Authorization", "Bearer " + trainer)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"pending_review":true}
					"""))
			.andExpect(jsonPath("$.discarded").value(false));

		// La cola paginada respeta el alcance y el tamaño
		mvc.perform(get("/api/questions/review-queue").param("size", "50").header("Authorization", "Bearer " + trainer))
			.andExpect(jsonPath("$.items[*].id", hasItem(questionId)));
		mvc.perform(get("/api/questions/review-queue")
				.param("status", "all")
				.header("Authorization", "Bearer " + otherTrainer))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.total").value(0));
		mvc.perform(get("/api/questions/review-queue").header("Authorization", "Bearer " + opositor))
			.andExpect(status().isForbidden());
		mvc.perform(get("/api/questions/review-queue")
				.param("status", "all").param("size", "1")
				.header("Authorization", "Bearer " + trainer))
			.andExpect(jsonPath("$.items.length()").value(1))
			.andExpect(jsonPath("$.total", org.hamcrest.Matchers.greaterThan(1)));
		mvc.perform(get("/api/questions/review-queue").param("size", "51").header("Authorization", "Bearer " + trainer))
			.andExpect(status().isUnprocessableEntity());

		// Anti-IDOR en creación: otro formador sin entitlement no puede inyectar preguntas en un itinerario ajeno
		mvc.perform(post("/api/questions")
				.header("Authorization", "Bearer " + otherTrainer)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"text":"Inyección en track ajeno","options":["A","B"],"correct_index":0,"track_id":%d}
					""".formatted(trackId)))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.detail").value("Itinerario no publicado o no activado para su cuenta"));
	}

	@Test
	void personalApiTokensAuthenticateRespectRoleAndRevokeImmediately() throws Exception {
		String adminJwt = login("admin@example.com", "DemoAdmin2024!");
		String trainerJwt = login("formador@example.com", "DemoFormador2024!");
		String opositorJwt = login("opositor@example.com", "DemoOpositor2024!");

		// Opositor crea un token personal acotado estrictamente a su rol opositor
		MvcResult opositorTokenRes = mvc.perform(post("/api/auth/api-tokens")
				.header("Authorization", "Bearer " + opositorJwt)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"name":"Tutor Claude opositor","expires_in_days":15}
					"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.scope").value("opositor"))
			.andExpect(jsonPath("$.token").isString())
			.andReturn();
		Integer opositorTokenId = JsonPath.read(opositorTokenRes.getResponse().getContentAsString(), "$.id");
		String opositorRawToken = JsonPath.read(opositorTokenRes.getResponse().getContentAsString(), "$.token");
		assertThat(opositorRawToken).startsWith("opo_pat_");

		// El token de opositor solo vale en su superficie MCP: la API REST de intentos revela la clave
		mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + opositorRawToken))
			.andExpect(status().isForbidden());
		mvc.perform(get("/api/questions/practice").param("track_id", demoTrack()).header("Authorization", "Bearer " + opositorRawToken))
			.andExpect(status().isForbidden());
		mvc.perform(get("/api/attempts/mine").header("Authorization", "Bearer " + opositorRawToken))
			.andExpect(status().isForbidden());
		mvc.perform(get("/api/auth/api-tokens").header("Authorization", "Bearer " + opositorRawToken))
			.andExpect(status().isForbidden());
		mvc.perform(delete("/api/auth/api-tokens/" + opositorTokenId).header("Authorization", "Bearer " + opositorJwt))
			.andExpect(status().isNoContent());

		// Configuración MCP refleja la superficie de la cuenta y no anuncia OAuth
		mvc.perform(get("/api/auth/mcp-config").header("Authorization", "Bearer " + opositorJwt))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.surface").value("opositor"))
			.andExpect(jsonPath("$.oauth_supported").value(false))
			.andExpect(jsonPath("$.auth_method").value("bearer_token"));
		mvc.perform(get("/api/auth/mcp-config").header("Authorization", "Bearer " + trainerJwt))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.surface").value("formador"));
		mvc.perform(get("/api/auth/mcp-config").header("Authorization", "Bearer " + adminJwt))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.surface").value("admin"));

		// Formador crea un token revocable
		MvcResult trainerTokenRes = mvc.perform(post("/api/auth/api-tokens")
				.header("Authorization", "Bearer " + trainerJwt)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"name":"Claude formador","expires_in_days":15}
					"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.scope").value("formador"))
			.andExpect(jsonPath("$.token").isString())
			.andExpect(jsonPath("$.token_prefix").isString())
			.andReturn();
		Integer trainerTokenId = JsonPath.read(trainerTokenRes.getResponse().getContentAsString(), "$.id");
		String trainerRawToken = JsonPath.read(trainerTokenRes.getResponse().getContentAsString(), "$.token");
		assertThat(trainerRawToken).startsWith("opo_pat_");

		// En BD nunca se guarda el token en claro, solo hash SHA-256 de 64 hex
		String storedHash = jdbc.queryForObject(
			"SELECT token_hash FROM api_tokens WHERE id = ?", String.class, trainerTokenId);
		assertThat(storedHash).hasSize(64).doesNotContain("opo_pat_").isNotEqualTo(trainerRawToken);

		// El listado no devuelve nunca el secreto
		mvc.perform(get("/api/auth/api-tokens").header("Authorization", "Bearer " + trainerJwt))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[?(@.id==" + trainerTokenId + ")].name", hasItem("Claude formador")))
			.andExpect(jsonPath("$[?(@.id==" + trainerTokenId + ")].token").isEmpty());

		// El token autentica en /api/auth/me y en rutas de formador, pero NO en /api/admin ni en /api/auth/api-tokens
		mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + trainerRawToken))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.email").value("formador@example.com"))
			.andExpect(jsonPath("$.role").value("formador"));
		mvc.perform(get("/api/groups").header("Authorization", "Bearer " + trainerRawToken))
			.andExpect(status().isOk());
		mvc.perform(get("/api/admin/cuerpos").header("Authorization", "Bearer " + trainerRawToken))
			.andExpect(status().isForbidden());
		mvc.perform(get("/api/auth/api-tokens").header("Authorization", "Bearer " + trainerRawToken))
			.andExpect(status().isForbidden());
		mvc.perform(post("/api/auth/api-tokens")
				.header("Authorization", "Bearer " + trainerRawToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"name":"Escalada prohibida"}
					"""))
			.andExpect(status().isForbidden());

		// Se ha registrado last_used_at
		assertThat(jdbc.queryForObject(
			"SELECT last_used_at FROM api_tokens WHERE id = ?", Object.class, trainerTokenId)).isNotNull();

		// Anti-IDOR: admin no puede revocar el token de otro usuario por /api/auth/api-tokens/{id}
		mvc.perform(delete("/api/auth/api-tokens/" + trainerTokenId).header("Authorization", "Bearer " + adminJwt))
			.andExpect(status().isNotFound());

		// Revocación propia -> efecto inmediato (401)
		mvc.perform(delete("/api/auth/api-tokens/" + trainerTokenId).header("Authorization", "Bearer " + trainerJwt))
			.andExpect(status().isNoContent());
		mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + trainerRawToken))
			.andExpect(status().isUnauthorized());

		// Token de admin funciona en rutas de admin y se bloquea en rutas exclusivas de formador
		MvcResult adminTokenRes = mvc.perform(post("/api/auth/api-tokens")
				.header("Authorization", "Bearer " + adminJwt)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"name":"ChatGPT admin","expires_in_days":7}
					"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.scope").value("administrador"))
			.andReturn();
		Integer adminTokenId = JsonPath.read(adminTokenRes.getResponse().getContentAsString(), "$.id");
		String adminRawToken = JsonPath.read(adminTokenRes.getResponse().getContentAsString(), "$.token");

		mvc.perform(get("/api/admin/cuerpos").header("Authorization", "Bearer " + adminRawToken))
			.andExpect(status().isOk());
		mvc.perform(get("/api/groups").header("Authorization", "Bearer " + adminRawToken))
			.andExpect(status().isForbidden());

		// Token expirado -> 401
		jdbc.update("UPDATE api_tokens SET expires_at = NOW() - INTERVAL '1 hour' WHERE id = ?", adminTokenId);
		mvc.perform(get("/api/admin/cuerpos").header("Authorization", "Bearer " + adminRawToken))
			.andExpect(status().isUnauthorized());

		// Token inexistente con prefijo opo_pat_ -> 401
		mvc.perform(get("/api/auth/me").header("Authorization", "Bearer opo_pat_tokeninexistentedeprueba1234567890"))
			.andExpect(status().isUnauthorized());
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
