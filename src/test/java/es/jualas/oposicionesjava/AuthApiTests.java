package es.jualas.oposicionesjava;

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
