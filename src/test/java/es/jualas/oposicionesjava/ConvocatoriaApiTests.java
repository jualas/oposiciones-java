package es.jualas.oposicionesjava;

import static org.assertj.core.api.Assertions.assertThat;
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
class ConvocatoriaApiTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void multiConvocatoriaLifecycleSyncsPrimaryAndHidesPrivateNotesFromTrainer() throws Exception {
		String admin = login("admin@example.com", "DemoAdmin2024!");
		String formador = login("formador@example.com", "DemoFormador2024!");

		String emailA = "conv-a-" + UUID.randomUUID() + "@example.com";
		String emailB = "conv-b-" + UUID.randomUUID() + "@example.com";
		registerOpositor(emailA);
		registerOpositor(emailB);
		String opositorA = login(emailA, "DemoOpositor2024!");
		String opositorB = login(emailB, "DemoOpositor2024!");

		Integer trackId = jdbc.queryForObject(
			"SELECT id FROM exam_tracks WHERE slug = 'constitucion-tronco-comun'", Integer.class);

		// Formador mete a opositorA en un grupo propio para verificar visibilidad de estado administrativo
		MvcResult groupRes = mvc.perform(post("/api/groups")
				.header("Authorization", "Bearer " + formador)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"name":"Grupo Conv %s","track_id":%d}
					""".formatted(UUID.randomUUID(), trackId)))
			.andExpect(status().isCreated())
			.andReturn();
		Integer groupId = JsonPath.read(groupRes.getResponse().getContentAsString(), "$.id");

		mvc.perform(post("/api/groups/" + groupId + "/members")
				.header("Authorization", "Bearer " + formador)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"user_email":"%s"}
					""".formatted(emailA)))
			.andExpect(status().isCreated());

		// Opositor no puede crear convocatorias de administración (403)
		mvc.perform(post("/api/admin/convocatorias")
				.header("Authorization", "Bearer " + opositorA)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"track_id":%d,"code":"forbidden-conv","title":"No permitido","year":2026}
					""".formatted(trackId)))
			.andExpect(status().isForbidden());

		// Admin rechaza URL insegura (422)
		mvc.perform(post("/api/admin/convocatorias")
				.header("Authorization", "Bearer " + admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"track_id":%d,"code":"bad-url-%s","title":"Mal URL","year":2026,"boe_url":"javascript:alert(1)"}
					""".formatted(trackId, UUID.randomUUID())))
			.andExpect(status().isUnprocessableContent());

		// Admin crea dos convocatorias publicadas y una en borrador
		String code1 = "conv-1-" + UUID.randomUUID();
		String code2 = "conv-2-" + UUID.randomUUID();
		String codeDraft = "conv-draft-" + UUID.randomUUID();

		Integer conv1Id = createConvocatoria(admin, trackId, code1, "Convocatoria Principal 2026", true);
		Integer conv2Id = createConvocatoria(admin, trackId, code2, "Convocatoria Secundaria 2026", true);
		Integer draftId = createConvocatoria(admin, trackId, codeDraft, "Convocatoria Borrador 2026", false);

		// Admin añade hito crítico a conv1 y valida rango de fechas
		mvc.perform(post("/api/admin/convocatorias/" + conv1Id + "/milestones")
				.header("Authorization", "Bearer " + admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"kind":"fin_instancias","title":"Rango inválido","starts_at":"2026-07-10","ends_at":"2026-07-01","is_critical":true}
					"""))
			.andExpect(status().isUnprocessableContent());

		mvc.perform(post("/api/admin/convocatorias/" + conv1Id + "/milestones")
				.header("Authorization", "Bearer " + admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"kind":"fecha_examen","title":"Examen oficial","starts_at":"2030-10-15","is_critical":true,"sort_order":5}
					"""))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.is_critical").value(true));

		// Opositor no ve la convocatoria borrador (404) ni puede seguirla
		mvc.perform(get("/api/convocatorias/" + draftId)
				.header("Authorization", "Bearer " + opositorA))
			.andExpect(status().isNotFound());
		mvc.perform(post("/api/me/convocatorias")
				.header("Authorization", "Bearer " + opositorA)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"convocatoria_id":%d}
					""".formatted(draftId)))
			.andExpect(status().isNotFound());

		// Formador no puede usar /api/me/convocatorias (403)
		mvc.perform(get("/api/me/convocatorias")
				.header("Authorization", "Bearer " + formador))
			.andExpect(status().isForbidden());

		// Opositor A sigue conv1 (se marca principal automáticamente y sincroniza users.convocatoria_id)
		MvcResult track1Res = mvc.perform(post("/api/me/convocatorias")
				.header("Authorization", "Bearer " + opositorA)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{
					  "convocatoria_id": %d,
					  "stage": "instancia_presentada",
					  "registration_ref": "REG-SECRETO-999",
					  "checklist": {"tasas": true, "titulo": false},
					  "personal_notes": "Nota privada que el formador nunca debe ver"
					}
					""".formatted(conv1Id)))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.is_primary").value(true))
			.andExpect(jsonPath("$.stage").value("instancia_presentada"))
			.andExpect(jsonPath("$.convocatoria.next_critical_milestone.title").value("Examen oficial"))
			.andReturn();
		Integer tracking1Id = JsonPath.read(track1Res.getResponse().getContentAsString(), "$.id");

		// Duplicar seguimiento devuelve 409
		mvc.perform(post("/api/me/convocatorias")
				.header("Authorization", "Bearer " + opositorA)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"convocatoria_id":%d}
					""".formatted(conv1Id)))
			.andExpect(status().isConflict());

		// Comprobamos sincronización con /api/auth/me e historial
		mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + opositorA))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.convocatoria_id").value(code1));
		mvc.perform(get("/api/auth/me/convocatoria-history").header("Authorization", "Bearer " + opositorA))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].new_convocatoria_id").value(code1))
			.andExpect(jsonPath("$[0].source").value("convocatoria_primary"));

		// Opositor A añade una segunda convocatoria en paralelo (no principal)
		MvcResult track2Res = mvc.perform(post("/api/me/convocatorias")
				.header("Authorization", "Bearer " + opositorA)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"convocatoria_id":%d,"stage":"preparando"}
					""".formatted(conv2Id)))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.is_primary").value(false))
			.andReturn();
		Integer tracking2Id = JsonPath.read(track2Res.getResponse().getContentAsString(), "$.id");

		// Anti-IDOR: Opositor B no puede editar ni eliminar el seguimiento de Opositor A (404)
		mvc.perform(patch("/api/me/convocatorias/" + tracking1Id)
				.header("Authorization", "Bearer " + opositorB)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"stage":"aprobado"}
					"""))
			.andExpect(status().isNotFound());
		mvc.perform(delete("/api/me/convocatorias/" + tracking1Id)
				.header("Authorization", "Bearer " + opositorB))
			.andExpect(status().isNotFound());

		// Formador ve el estado administrativo en /api/dashboard/trainer-summary, pero NUNCA notas ni checklist
		MvcResult summaryRes = mvc.perform(get("/api/dashboard/trainer-summary")
				.header("Authorization", "Bearer " + formador))
			.andExpect(status().isOk())
			.andReturn();
		String summaryJson = summaryRes.getResponse().getContentAsString();
		assertThat(summaryJson).contains("instancia_presentada");
		assertThat(summaryJson).contains("Convocatoria Principal 2026");
		assertThat(summaryJson).doesNotContain("REG-SECRETO-999");
		assertThat(summaryJson).doesNotContain("Nota privada que el formador nunca debe ver");
		assertThat(summaryJson).doesNotContain("tasas");

		// Opositor A promociona conv2 a principal -> desmarca conv1 y actualiza users.convocatoria_id
		mvc.perform(patch("/api/me/convocatorias/" + tracking2Id)
				.header("Authorization", "Bearer " + opositorA)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"is_primary":true,"stage":"admitido_definitivo"}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.is_primary").value(true))
			.andExpect(jsonPath("$.stage").value("admitido_definitivo"));

		mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + opositorA))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.convocatoria_id").value(code2));

		// Al borrar la principal (conv2), conv1 pasa automáticamente a ser principal
		mvc.perform(delete("/api/me/convocatorias/" + tracking2Id)
				.header("Authorization", "Bearer " + opositorA))
			.andExpect(status().isNoContent());

		mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + opositorA))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.convocatoria_id").value(code1));
		mvc.perform(get("/api/me/convocatorias").header("Authorization", "Bearer " + opositorA))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].is_primary").value(true));
	}

	@Test
	void followedConvocatoriaCannotBeDeletedButCanBeUnpublished() throws Exception {
		String admin = login("admin@example.com", "DemoAdmin2024!");
		String email = "conv-del-" + UUID.randomUUID() + "@example.com";
		registerOpositor(email);
		String opositor = login(email, "DemoOpositor2024!");
		Integer trackId = jdbc.queryForObject(
			"SELECT id FROM exam_tracks WHERE slug = 'constitucion-tronco-comun'", Integer.class);
		String code = "conv-del-" + UUID.randomUUID();
		Integer id = createConvocatoria(admin, trackId, code, "Convocatoria seguida", true);

		MvcResult tracked = mvc.perform(post("/api/me/convocatorias")
				.header("Authorization", "Bearer " + opositor)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"convocatoria_id":%d,"personal_notes":"Mis notas"}
					""".formatted(id)))
			.andExpect(status().isCreated())
			.andReturn();
		Integer trackingId = JsonPath.read(tracked.getResponse().getContentAsString(), "$.id");

		mvc.perform(delete("/api/admin/convocatorias/" + id).header("Authorization", "Bearer " + admin))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("Despublícala")));

		mvc.perform(patch("/api/admin/convocatorias/" + id)
				.header("Authorization", "Bearer " + admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"is_published":false}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.is_published").value(false));
		mvc.perform(get("/api/me/convocatorias").header("Authorization", "Bearer " + opositor))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0].personal_notes").value("Mis notas"));

		// Declarada en el perfil sin seguimiento: tampoco se borra.
		mvc.perform(delete("/api/me/convocatorias/" + trackingId).header("Authorization", "Bearer " + opositor))
			.andExpect(status().isNoContent());
		jdbc.update("UPDATE users SET convocatoria_id = ? WHERE email = ?", code, email);
		mvc.perform(delete("/api/admin/convocatorias/" + id).header("Authorization", "Bearer " + admin))
			.andExpect(status().isConflict());

		jdbc.update("UPDATE users SET convocatoria_id = NULL WHERE email = ?", email);
		mvc.perform(delete("/api/admin/convocatorias/" + id).header("Authorization", "Bearer " + admin))
			.andExpect(status().isNoContent());
	}

	private Integer createConvocatoria(
			String adminToken, Integer trackId, String code, String title, boolean published) throws Exception {
		MvcResult res = mvc.perform(post("/api/admin/convocatorias")
				.header("Authorization", "Bearer " + adminToken)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"track_id":%d,"code":"%s","title":"%s","year":2026,"is_published":%s}
					""".formatted(trackId, code, title, published)))
			.andExpect(status().isCreated())
			.andReturn();
		return JsonPath.read(res.getResponse().getContentAsString(), "$.id");
	}

	private void registerOpositor(String email) throws Exception {
		mvc.perform(post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"email":"%s","password":"DemoOpositor2024!","full_name":"Opositor Conv"}
					""".formatted(email)))
			.andExpect(status().isCreated());
	}

	private String login(String email, String password) throws Exception {
		MvcResult res = mvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"email":"%s","password":"%s"}
					""".formatted(email, password)))
			.andExpect(status().isOk())
			.andReturn();
		return JsonPath.read(res.getResponse().getContentAsString(), "$.access_token");
	}
}
