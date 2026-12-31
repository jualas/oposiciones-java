package es.jualas.oposicionesjava;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import com.jayway.jsonpath.JsonPath;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Set;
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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiContractTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Test
	void implementedResponsesMatchSavedContract() throws Exception {
		OpenApiContract contract = new OpenApiContract(Path.of("contracts/openapi.json"));
		Set<String> covered = new LinkedHashSet<>();

		check(contract, covered, "GET", "/api/health", get("/api/health"));

		String email = "contrato-" + UUID.randomUUID() + "@example.com";
		MvcResult registered = check(contract, covered, "POST", "/api/auth/register", post("/api/auth/register")
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"email":"%s","password":"DemoNueva2024!","full_name":"Contrato demo"}
				""".formatted(email)));
		Integer newUserId = JsonPath.read(registered.getResponse().getContentAsString(), "$.id");

		MvcResult freshLogin = check(contract, covered, "POST", "/api/auth/login", post("/api/auth/login")
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"email":"%s","password":"DemoNueva2024!"}
				""".formatted(email)));
		String fresh = JsonPath.read(freshLogin.getResponse().getContentAsString(), "$.access_token");
		String freshRefresh = JsonPath.read(freshLogin.getResponse().getContentAsString(), "$.refresh_token");
		MvcResult refreshed = check(contract, covered, "POST", "/api/auth/refresh", post("/api/auth/refresh")
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"refresh_token":"%s"}
				""".formatted(freshRefresh)));
		String rotatedRefresh = JsonPath.read(refreshed.getResponse().getContentAsString(), "$.refresh_token");
		check(contract, covered, "POST", "/api/auth/logout", post("/api/auth/logout")
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"refresh_token":"%s"}
				""".formatted(rotatedRefresh)));
		check(contract, covered, "GET", "/api/auth/me", authed(get("/api/auth/me"), fresh));
		check(contract, covered, "GET", "/api/auth/mcp-config", authed(get("/api/auth/mcp-config"), fresh));
		check(contract, covered, "PATCH", "/api/auth/me/convocatoria", authed(patch("/api/auth/me/convocatoria"), fresh)
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"convocatoria_id":"demo-2026"}
				"""));
		check(contract, covered, "GET", "/api/auth/me/convocatoria-history",
			authed(get("/api/auth/me/convocatoria-history"), fresh));

		String opositor = login(contract, covered, "opositor@example.com", "DemoOpositor2024!");
		MvcResult me = check(contract, covered, "GET", "/api/auth/me", authed(get("/api/auth/me"), opositor));
		Integer opositorId = JsonPath.read(me.getResponse().getContentAsString(), "$.id");
		MvcResult practice = check(contract, covered, "GET", "/api/questions/practice",
			authed(get("/api/questions/practice").param("track_id", demoTrack()).param("limit", "3"), opositor));
		Integer questionId = JsonPath.read(practice.getResponse().getContentAsString(), "$[0].id");
		check(contract, covered, "POST", "/api/attempts", authed(post("/api/attempts"), opositor)
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"question_id":%d,"selected_index":0}
				""".formatted(questionId)));
		check(contract, covered, "GET", "/api/attempts/mine", authed(get("/api/attempts/mine"), opositor));
		check(contract, covered, "GET", "/api/me/member-groups", authed(get("/api/me/member-groups"), opositor));
		check(contract, covered, "GET", "/api/exam-tracks", authed(get("/api/exam-tracks"), opositor));

		Integer demoGroupId = jdbc.queryForObject(
			"SELECT id FROM groups WHERE name = 'Grupo demo Constitución'", Integer.class);
		check(contract, covered, "GET", "/api/groups/{group_id}/syllabus-visible",
			authed(get("/api/groups/" + demoGroupId + "/syllabus-visible"), opositor));

		String formador = login(contract, covered, "formador@example.com", "DemoFormador2024!");
		MvcResult trainer = check(contract, covered, "GET", "/api/auth/me", authed(get("/api/auth/me"), formador));
		Integer trainerId = JsonPath.read(trainer.getResponse().getContentAsString(), "$.id");
		Integer trackId = jdbc.queryForObject(
			"SELECT id FROM exam_tracks WHERE slug = 'constitucion-tronco-comun'", Integer.class);

		check(contract, covered, "GET", "/api/groups", authed(get("/api/groups"), formador));
		MvcResult group = check(contract, covered, "POST", "/api/groups", authed(post("/api/groups"), formador)
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"name":"Grupo contrato %s","track_id":%d}
				""".formatted(UUID.randomUUID(), trackId)));
		Integer groupId = JsonPath.read(group.getResponse().getContentAsString(), "$.id");
		check(contract, covered, "PATCH", "/api/groups/{group_id}",
			authed(patch("/api/groups/" + groupId), formador)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"description":"Grupo de contrato"}
					"""));
		check(contract, covered, "POST", "/api/groups/{group_id}/members",
			authed(post("/api/groups/" + groupId + "/members"), formador)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"user_email":"%s"}
					""".formatted(email)));
		check(contract, covered, "GET", "/api/groups/{group_id}/members",
			authed(get("/api/groups/" + groupId + "/members"), formador));

		check(contract, covered, "GET", "/api/questions", authed(get("/api/questions"), formador));
		check(contract, covered, "GET", "/api/questions/review-queue",
			authed(get("/api/questions/review-queue").param("status", "all"), formador));
		MvcResult createdQuestion = check(contract, covered, "POST", "/api/questions", authed(post("/api/questions"), formador)
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"text":"Pregunta de contrato","options":["A","B"],"correct_index":1,"article_ref":"Art. 1","group_id":%d,"track_id":%d,"pending_review":true}
				""".formatted(groupId, trackId)));
		Integer createdQuestionId = JsonPath.read(createdQuestion.getResponse().getContentAsString(), "$.id");
		check(contract, covered, "PATCH", "/api/questions/{question_id}/review",
			authed(patch("/api/questions/" + createdQuestionId + "/review"), formador)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"pending_review":false}
					"""));

		MvcResult syllabus = check(contract, covered, "POST", "/api/groups/{group_id}/syllabi",
			authed(post("/api/groups/" + groupId + "/syllabi"), formador)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"title":"Temario contrato","track_id":%d}
					""".formatted(trackId)));
		Integer syllabusId = JsonPath.read(syllabus.getResponse().getContentAsString(), "$.id");
		check(contract, covered, "GET", "/api/groups/{group_id}/syllabi",
			authed(get("/api/groups/" + groupId + "/syllabi"), formador));
		check(contract, covered, "PATCH", "/api/syllabi/{syllabus_id}",
			authed(patch("/api/syllabi/" + syllabusId), formador)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"title":"Temario contrato revisado"}
					"""));
		MvcResult item = check(contract, covered, "POST", "/api/syllabi/{syllabus_id}/items",
			authed(post("/api/syllabi/" + syllabusId + "/items"), formador)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"title":"Bloque contrato","body":"Texto demo","sort_order":0}
					"""));
		Integer itemId = JsonPath.read(item.getResponse().getContentAsString(), "$.id");
		check(contract, covered, "GET", "/api/syllabi/{syllabus_id}/items",
			authed(get("/api/syllabi/" + syllabusId + "/items"), formador));
		check(contract, covered, "PATCH", "/api/syllabus-items/{item_id}",
			authed(patch("/api/syllabus-items/" + itemId), formador)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"title":"Bloque contrato revisado"}
					"""));
		check(contract, covered, "POST", "/api/syllabus-items/{item_id}/schedule",
			authed(post("/api/syllabus-items/" + itemId + "/schedule"), formador)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"opens_at":"2026-01-15T09:00:00"}
					"""));
		check(contract, covered, "GET", "/api/groups/{group_id}/syllabus-visible",
			authed(get("/api/groups/" + groupId + "/syllabus-visible"), fresh));

		MvcResult disposable = check(contract, covered, "POST", "/api/syllabi/{syllabus_id}/items",
			authed(post("/api/syllabi/" + syllabusId + "/items"), formador)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"title":"Bloque temporal","sort_order":1}
					"""));
		Integer disposableId = JsonPath.read(disposable.getResponse().getContentAsString(), "$.id");
		check(contract, covered, "DELETE", "/api/syllabus-items/{item_id}",
			authed(delete("/api/syllabus-items/" + disposableId), formador));

		check(contract, covered, "GET", "/api/dashboard/trainer-summary",
			authed(get("/api/dashboard/trainer-summary"), formador));

		String admin = login(contract, covered, "admin@example.com", "DemoAdmin2024!");
		check(contract, covered, "POST", "/api/auth/switch-role",
			authed(post("/api/auth/switch-role"), admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"role":"formador"}
					"""));
		String slug = "contrato-" + UUID.randomUUID();
		MvcResult createdTrack = check(contract, covered, "POST", "/api/admin/exam-tracks",
			authed(post("/api/admin/exam-tracks"), admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"slug":"%s","title":"Itinerario contrato"}
					""".formatted(slug)));
		Integer adminTrackId = JsonPath.read(createdTrack.getResponse().getContentAsString(), "$.id");
		check(contract, covered, "PATCH", "/api/admin/exam-tracks/{track_id}",
			authed(patch("/api/admin/exam-tracks/" + adminTrackId), admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"title":"Itinerario contrato revisado","is_published":true}
					"""));
		check(contract, covered, "GET", "/api/admin/entitlements", authed(get("/api/admin/entitlements"), admin));
		check(contract, covered, "POST", "/api/admin/entitlements", authed(post("/api/admin/entitlements"), admin)
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"trainer_email":"formador@example.com","track_id":%d}
				""".formatted(adminTrackId)));
		check(contract, covered, "DELETE", "/api/admin/entitlements",
			authed(delete("/api/admin/entitlements")
				.param("trainer_id", trainerId.toString())
				.param("track_id", adminTrackId.toString()), admin));
		check(contract, covered, "GET", "/api/admin/cuerpos", authed(get("/api/admin/cuerpos"), admin));
		String cuerpoId = firstPreparableCuerpoId();
		check(contract, covered, "POST", "/api/admin/cuerpos/{cuerpo_id}/preparar",
			authed(post("/api/admin/cuerpos/" + cuerpoId + "/preparar"), admin));
		check(contract, covered, "GET", "/api/admin/trainer-stats", authed(get("/api/admin/trainer-stats"), admin));
		check(contract, covered, "PATCH", "/api/admin/users/{user_id}/convocatoria",
			authed(patch("/api/admin/users/" + opositorId + "/convocatoria"), admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"convocatoria_id":"demo-admin-2026"}
					"""));

		String packageBody = java.nio.file.Files.readString(Path.of("contracts/examples/paquete-contenido.ejemplo.json"));
		check(contract, covered, "POST", "/api/admin/content-packages", authed(post("/api/admin/content-packages"), admin)
			.contentType(MediaType.APPLICATION_JSON)
			.content(packageBody));
		Integer packageTrackId = jdbc.queryForObject(
			"SELECT track_id FROM content_packages WHERE package_id = ?",
			Integer.class, JsonPath.<String>read(packageBody, "$.package_id"));
		check(contract, covered, "GET", "/api/exam-tracks/{track_id}/topics",
			authed(get("/api/exam-tracks/" + packageTrackId + "/topics"), admin));
		check(contract, covered, "GET", "/api/exam-tracks/{track_id}/syllabus-diff",
			authed(get("/api/exam-tracks/" + packageTrackId + "/syllabus-diff"), admin));
		check(contract, covered, "POST", "/api/admin/content-packages/{package_id}/topics",
			authed(post("/api/admin/content-packages/" + JsonPath.<String>read(packageBody, "$.package_id") + "/topics"), admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"topics":{"demo-oficial-1":"demo-tema-1"}}
					"""));
		Integer packageQuestionId = jdbc.queryForObject(
			"SELECT min(id) FROM questions WHERE track_id = ?", Integer.class, packageTrackId);
		check(contract, covered, "PATCH", "/api/questions/{question_id}/topic",
			authed(patch("/api/questions/" + packageQuestionId + "/topic"), admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"syllabus_uid":"demo-tema-1"}
					"""));

		MvcResult createdToken = check(contract, covered, "POST", "/api/auth/api-tokens",
			authed(post("/api/auth/api-tokens"), admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"name":"Token contrato","expires_in_days":7}
					"""));
		Integer tokenId = JsonPath.read(createdToken.getResponse().getContentAsString(), "$.id");
		check(contract, covered, "GET", "/api/auth/api-tokens", authed(get("/api/auth/api-tokens"), admin));
		check(contract, covered, "DELETE", "/api/auth/api-tokens/{token_id}",
			authed(delete("/api/auth/api-tokens/" + tokenId), admin));

		String convCode = "conv-contrato-" + UUID.randomUUID();
		MvcResult createdConv = check(contract, covered, "POST", "/api/admin/convocatorias",
			authed(post("/api/admin/convocatorias"), admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"track_id":%d,"code":"%s","title":"Convocatoria contrato 2026","year":2026,"turn":"libre","seats":50,"boe_url":"https://www.boe.es/diario_boe/txt.php?id=BOE-A-2026-1","phase":"instancias_abiertas","is_published":true}
					""".formatted(trackId, convCode)));
		Integer convId = JsonPath.read(createdConv.getResponse().getContentAsString(), "$.id");
		check(contract, covered, "PATCH", "/api/admin/convocatorias/{convocatoria_id}",
			authed(patch("/api/admin/convocatorias/" + convId), admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"phase":"admitidos_provisionales","seats":60}
					"""));
		MvcResult createdMilestone = check(contract, covered, "POST", "/api/admin/convocatorias/{convocatoria_id}/milestones",
			authed(post("/api/admin/convocatorias/" + convId + "/milestones"), admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"kind":"fin_instancias","title":"Fin plazo instancias","starts_at":"2026-06-01","ends_at":"2026-06-20","is_critical":true,"sort_order":1}
					"""));
		Integer milestoneId = JsonPath.read(createdMilestone.getResponse().getContentAsString(), "$.id");
		check(contract, covered, "PATCH", "/api/admin/convocatorias/{convocatoria_id}/milestones/{milestone_id}",
			authed(patch("/api/admin/convocatorias/" + convId + "/milestones/" + milestoneId), admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"title":"Fin plazo instancias (ampliado)","ends_at":"2026-06-25"}
					"""));
		check(contract, covered, "GET", "/api/convocatorias", authed(get("/api/convocatorias"), opositor));
		check(contract, covered, "GET", "/api/convocatorias/{convocatoria_id}",
			authed(get("/api/convocatorias/" + convId), opositor));

		MvcResult tracked = check(contract, covered, "POST", "/api/me/convocatorias",
			authed(post("/api/me/convocatorias"), fresh)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"convocatoria_id":%d,"stage":"instancia_presentada","registration_ref":"REG-2026-001","checklist":{"tasas_pagadas":true},"personal_notes":"Nota privada"}
					""".formatted(convId)));
		Integer trackingId = JsonPath.read(tracked.getResponse().getContentAsString(), "$.id");
		check(contract, covered, "GET", "/api/me/convocatorias", authed(get("/api/me/convocatorias"), fresh));
		check(contract, covered, "PATCH", "/api/me/convocatorias/{tracking_id}",
			authed(patch("/api/me/convocatorias/" + trackingId), fresh)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"stage":"admitido_provisional","checklist":{"tasas_pagadas":true,"lista_revisada":true}}
					"""));
		check(contract, covered, "DELETE", "/api/me/convocatorias/{tracking_id}",
			authed(delete("/api/me/convocatorias/" + trackingId), fresh));

		check(contract, covered, "DELETE", "/api/admin/convocatorias/{convocatoria_id}/milestones/{milestone_id}",
			authed(delete("/api/admin/convocatorias/" + convId + "/milestones/" + milestoneId), admin));
		check(contract, covered, "DELETE", "/api/admin/convocatorias/{convocatoria_id}",
			authed(delete("/api/admin/convocatorias/" + convId), admin));

		assertEquals(contract.implementedOperations(), covered, "Faltan operaciones del contrato");
		// El alta nueva queda cubierta por register; el id solo documenta que la respuesta trae usuario.
		assertEquals(email, JsonPath.read(registered.getResponse().getContentAsString(), "$.email"));
		if (newUserId == null) {
			throw new AssertionError("El registro no devolvió id");
		}
	}

	/** La práctica no mezcla oposiciones: otros tests dejan más bancos aprobados en la misma base. */
	private String demoTrack() {
		return String.valueOf(jdbc.queryForObject(
			"SELECT id FROM exam_tracks WHERE slug = 'constitucion-tronco-comun'", Integer.class));
	}

	private String login(OpenApiContract contract, Set<String> covered, String email, String password) throws Exception {
		MvcResult result = check(contract, covered, "POST", "/api/auth/login", post("/api/auth/login")
			.contentType(MediaType.APPLICATION_JSON)
			.content("""
				{"email":"%s","password":"%s"}
				""".formatted(email, password)));
		return JsonPath.read(result.getResponse().getContentAsString(), "$.access_token");
	}

	private MvcResult check(
			OpenApiContract contract,
			Set<String> covered,
			String method,
			String path,
			MockHttpServletRequestBuilder request) throws Exception {
		MvcResult result = mvc.perform(request).andReturn();
		contract.assertSuccess(method, path, result.getResponse().getStatus(), result.getResponse().getContentAsString());
		covered.add(method + " " + path);
		return result;
	}

	private static MockHttpServletRequestBuilder authed(MockHttpServletRequestBuilder request, String token) {
		return request.header("Authorization", "Bearer " + token);
	}

	private static String firstPreparableCuerpoId() throws Exception {
		com.fasterxml.jackson.databind.JsonNode root = new com.fasterxml.jackson.databind.ObjectMapper()
			.readTree(java.nio.file.Files.readString(Path.of("src/main/resources/catalog/cuerpos_catalogo.json")));
		for (com.fasterxml.jackson.databind.JsonNode item : root.path("cuerpos")) {
			boolean preparable = !item.has("preparable") || item.path("preparable").asBoolean(true);
			if (preparable) {
				return item.path("id").asText();
			}
		}
		throw new AssertionError("El catálogo no tiene un cuerpo preparable");
	}
}
