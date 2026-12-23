package es.jualas.oposicionesjava;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class AuthApiTests {

	@Autowired
	MockMvc mvc;

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	JwtEncoder jwtEncoder;

	@Test
	void swaggerStaysClosedWhenOpenApiIsDisabled() throws Exception {
		mvc.perform(get("/v3/api-docs")).andExpect(status().isUnauthorized());
		mvc.perform(get("/swagger-ui.html")).andExpect(status().isUnauthorized());
	}

	@Test
	void registerLoginAndMeMatchContract() throws Exception {
		String email = "alta-" + UUID.randomUUID() + "@example.com";
		mvc.perform(post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"email":"%s","password":"DemoNueva2024!","full_name":"Alta demo"}
					""".formatted(email)))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.email").value(email))
			.andExpect(jsonPath("$.role").value("opositor"))
			.andExpect(jsonPath("$.is_active").value(true));

		String token = login(email, "DemoNueva2024!");
		mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.email").value(email))
			.andExpect(jsonPath("$.role").value("opositor"));
	}

	@Test
	void demoUsersCanLogin() throws Exception {
		login("opositor@example.com", "DemoOpositor2024!");
		login("formador@example.com", "DemoFormador2024!");
		login("admin@example.com", "DemoAdmin2024!");
	}

	@Test
	void invalidEmailOrShortPasswordIsRejected() throws Exception {
		mvc.perform(post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"email":"no-es-email","password":"corta"}
					"""))
			.andExpect(status().isUnprocessableEntity())
			.andExpect(jsonPath("$.detail").exists());
	}

	@Test
	void registerAsFormadorIsForbidden() throws Exception {
		mvc.perform(post("/api/auth/register")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"email":"otro-formador@example.com","password":"DemoFormador2024!","role":"formador"}
					"""))
			.andExpect(status().isForbidden());
	}

	@Test
	void badCredentialsAreUnauthorized() throws Exception {
		mvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"email":"opositor@example.com","password":"incorrecta1"}
					"""))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.detail").value("Credenciales inválidas"));
	}

	@Test
	void expiredOrTamperedTokenIsUnauthorized() throws Exception {
		String expired = jwtEncoder.encode(JwtEncoderParameters.from(
			JwsHeader.with(MacAlgorithm.HS256).build(),
			JwtClaimsSet.builder()
				.subject("opositor@example.com")
				.claim("uid", 2)
				.claim("role", "opositor")
				.issuedAt(Instant.now().minusSeconds(120))
				.expiresAt(Instant.now().minusSeconds(60))
				.build()))
			.getTokenValue();
		mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + expired))
			.andExpect(status().isUnauthorized());

		String valid = login("opositor@example.com", "DemoOpositor2024!");
		String tampered = valid.substring(0, valid.length() - 4) + "xxxx";
		mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + tampered))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void opositorCannotAccessFormadorOrAdminRoutes() throws Exception {
		String token = login("opositor@example.com", "DemoOpositor2024!");
		mvc.perform(get("/api/groups/1/members").header("Authorization", "Bearer " + token))
			.andExpect(status().isForbidden());
		mvc.perform(get("/api/admin/users/1/convocatoria").header("Authorization", "Bearer " + token))
			.andExpect(status().isForbidden());
	}

	@Test
	void formadorCannotAccessAdminRoutes() throws Exception {
		String token = login("formador@example.com", "DemoFormador2024!");
		mvc.perform(get("/api/admin/users/1/convocatoria").header("Authorization", "Bearer " + token))
			.andExpect(status().isForbidden());
	}

	@Test
	void shortLivedJwtRefreshesWithRotationAndRevokesOnReuseOrLogout() throws Exception {
		MvcResult loginRes = mvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"email":"opositor@example.com","password":"DemoOpositor2024!"}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.expires_in").value(3600))
			.andExpect(jsonPath("$.refresh_token").isString())
			.andReturn();
		String rt1 = JsonPath.read(loginRes.getResponse().getContentAsString(), "$.refresh_token");
		assertThat(rt1).startsWith("opo_rt_");

		// Rotación normal -> emite rt2 y nuevo access_token
		MvcResult refRes = mvc.perform(post("/api/auth/refresh")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"refresh_token":"%s"}
					""".formatted(rt1)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.expires_in").value(3600))
			.andExpect(jsonPath("$.refresh_token").isString())
			.andReturn();
		String access2 = JsonPath.read(refRes.getResponse().getContentAsString(), "$.access_token");
		String rt2 = JsonPath.read(refRes.getResponse().getContentAsString(), "$.refresh_token");
		assertThat(rt2).isNotEqualTo(rt1);

		mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + access2))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.email").value("opositor@example.com"));

		// Reutilizar rt1 ya rotado -> 401 y revoca TODA la familia (rt2 también deja de valer)
		mvc.perform(post("/api/auth/refresh")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"refresh_token":"%s"}
					""".formatted(rt1)))
			.andExpect(status().isUnauthorized());
		mvc.perform(post("/api/auth/refresh")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"refresh_token":"%s"}
					""".formatted(rt2)))
			.andExpect(status().isUnauthorized());

		// Logout revoca la familia inmediatamente
		MvcResult loginRes2 = mvc.perform(post("/api/auth/login")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"email":"opositor@example.com","password":"DemoOpositor2024!"}
					"""))
			.andExpect(status().isOk())
			.andReturn();
		String rtLogout = JsonPath.read(loginRes2.getResponse().getContentAsString(), "$.refresh_token");
		mvc.perform(post("/api/auth/logout")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"refresh_token":"%s"}
					""".formatted(rtLogout)))
			.andExpect(status().isNoContent());
		mvc.perform(post("/api/auth/refresh")
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"refresh_token":"%s"}
					""".formatted(rtLogout)))
			.andExpect(status().isUnauthorized());
	}

	@Test
	void adminCanSwitchActiveProfileWithoutReloginAndNonAdminsCannot() throws Exception {
		String admin = login("admin@example.com", "DemoAdmin2024!");
		String formador = login("formador@example.com", "DemoFormador2024!");
		String opositor = login("opositor@example.com", "DemoOpositor2024!");

		// Admin ve los 3 perfiles disponibles
		mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + admin))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.role").value("administrador"))
			.andExpect(jsonPath("$.base_role").value("administrador"))
			.andExpect(jsonPath("$.available_roles.length()").value(3));

		// Formador y opositor jamás pueden cambiar de perfil (403)
		mvc.perform(post("/api/auth/switch-role")
				.header("Authorization", "Bearer " + formador)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"role":"administrador"}
					"""))
			.andExpect(status().isForbidden());
		mvc.perform(post("/api/auth/switch-role")
				.header("Authorization", "Bearer " + opositor)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"role":"formador"}
					"""))
			.andExpect(status().isForbidden());

		// Un API token personal de admin tampoco puede cambiar de perfil (403)
		MvcResult patRes = mvc.perform(post("/api/auth/api-tokens")
				.header("Authorization", "Bearer " + admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"name":"PAT sin switch","expires_in_days":7}
					"""))
			.andExpect(status().isCreated())
			.andReturn();
		String adminPat = JsonPath.read(patRes.getResponse().getContentAsString(), "$.token");
		mvc.perform(post("/api/auth/switch-role")
				.header("Authorization", "Bearer " + adminPat)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"role":"formador"}
					"""))
			.andExpect(status().isForbidden());

		// Admin cambia a vista FORMADOR: usa rutas de formador y se bloquean rutas /api/admin/**
		MvcResult asFormadorRes = mvc.perform(post("/api/auth/switch-role")
				.header("Authorization", "Bearer " + admin)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"role":"formador"}
					"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.access_token").isString())
			.andReturn();
		String adminAsFormador = JsonPath.read(asFormadorRes.getResponse().getContentAsString(), "$.access_token");

		mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + adminAsFormador))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.role").value("formador"))
			.andExpect(jsonPath("$.base_role").value("administrador"));
		mvc.perform(get("/api/groups").header("Authorization", "Bearer " + adminAsFormador))
			.andExpect(status().isOk());
		mvc.perform(get("/api/dashboard/trainer-summary").header("Authorization", "Bearer " + adminAsFormador))
			.andExpect(status().isOk());
		mvc.perform(get("/api/exam-tracks").header("Authorization", "Bearer " + adminAsFormador))
			.andExpect(status().isOk());
		mvc.perform(get("/api/admin/cuerpos").header("Authorization", "Bearer " + adminAsFormador))
			.andExpect(status().isForbidden());

		// Desde vista FORMADOR cambia directamente a vista OPOSITOR sin desloguear
		MvcResult asOpositorRes = mvc.perform(post("/api/auth/switch-role")
				.header("Authorization", "Bearer " + adminAsFormador)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"role":"opositor"}
					"""))
			.andExpect(status().isOk())
			.andReturn();
		String adminAsOpositor = JsonPath.read(asOpositorRes.getResponse().getContentAsString(), "$.access_token");

		mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + adminAsOpositor))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.role").value("opositor"))
			.andExpect(jsonPath("$.base_role").value("administrador"));
		mvc.perform(get("/api/questions/practice").param("track_id", demoTrack()).header("Authorization", "Bearer " + adminAsOpositor))
			.andExpect(status().isOk());
		mvc.perform(get("/api/auth/me/convocatoria-history").header("Authorization", "Bearer " + adminAsOpositor))
			.andExpect(status().isOk());
		mvc.perform(get("/api/groups").header("Authorization", "Bearer " + adminAsOpositor))
			.andExpect(status().isForbidden());
		mvc.perform(get("/api/admin/cuerpos").header("Authorization", "Bearer " + adminAsOpositor))
			.andExpect(status().isForbidden());

		// Y vuelve a ADMINISTRADOR en un clic recuperando /api/admin/**
		MvcResult backAdminRes = mvc.perform(post("/api/auth/switch-role")
				.header("Authorization", "Bearer " + adminAsOpositor)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
					{"role":"administrador"}
					"""))
			.andExpect(status().isOk())
			.andReturn();
		String backAdmin = JsonPath.read(backAdminRes.getResponse().getContentAsString(), "$.access_token");
		mvc.perform(get("/api/admin/cuerpos").header("Authorization", "Bearer " + backAdmin))
			.andExpect(status().isOk());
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
			.andExpect(jsonPath("$.access_token").isString())
			.andExpect(jsonPath("$.token_type").value("bearer"))
			.andReturn();
		return JsonPath.read(result.getResponse().getContentAsString(), "$.access_token");
	}
}
