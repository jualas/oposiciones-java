package es.jualas.oposicionesjava.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import es.jualas.oposicionesjava.service.ApiTokenService;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;

@Configuration
public class SecurityConfig {

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder(12);
	}

	@Bean
	SecretKey jwtSecretKey(JwtProperties properties) {
		return new SecretKeySpec(properties.secret().getBytes(StandardCharsets.UTF_8), "HmacSHA256");
	}

	@Bean
	JwtDecoder jwtDecoder(SecretKey jwtSecretKey, ApiTokenService apiTokenService) {
		JwtDecoder delegate = NimbusJwtDecoder.withSecretKey(jwtSecretKey).macAlgorithm(MacAlgorithm.HS256).build();
		return token -> {
			if (ApiTokenService.isPersonalApiToken(token)) {
				return apiTokenService.authenticate(token)
					.orElseThrow(() -> new BadJwtException("Token inválido"));
			}
			return delegate.decode(token);
		};
	}

	@Bean
	JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
		return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
	}

	@Bean
	JwtAuthenticationConverter jwtAuthenticationConverter() {
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setPrincipalClaimName("sub");
		converter.setJwtGrantedAuthoritiesConverter(jwt -> {
			String role = jwt.getClaimAsString("role");
			if (role == null || role.isBlank()) {
				return List.of();
			}
			return List.of(new SimpleGrantedAuthority("ROLE_" + role.toUpperCase(Locale.ROOT)));
		});
		return converter;
	}

	@Bean
	OpositorApiTokenFilter opositorApiTokenFilter(RestAuthHandlers authHandlers) {
		return new OpositorApiTokenFilter(authHandlers);
	}

	@Bean
	SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			JwtAuthenticationConverter jwtAuthenticationConverter,
			RestAuthHandlers authHandlers,
			OpositorApiTokenFilter opositorApiTokenFilter,
			@Value("${springdoc.api-docs.enabled:false}") boolean openApiEnabled) throws Exception {
		http
			.csrf(csrf -> csrf.disable())
			.httpBasic(basic -> basic.disable())
			.formLogin(form -> form.disable())
			.cors(cors -> cors.disable())
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(auth -> {
				auth.requestMatchers("/api/health", "/actuator/health", "/actuator/health/**").permitAll()
					.requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login", "/api/auth/refresh", "/api/auth/logout").permitAll();
				if (openApiEnabled) {
					auth.requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs", "/v3/api-docs/**")
						.permitAll();
				}
				auth.requestMatchers("/mcp/**").authenticated()
					.requestMatchers("/api/admin/**").hasRole("ADMINISTRADOR")
					.requestMatchers(HttpMethod.GET, "/api/groups/*/syllabus-visible").authenticated()
					.requestMatchers("/api/groups/**").hasRole("FORMADOR")
					.requestMatchers(HttpMethod.GET, "/api/questions/practice").authenticated()
					.requestMatchers(HttpMethod.GET, "/api/questions", "/api/questions/")
						.hasAnyRole("FORMADOR", "ADMINISTRADOR")
					.requestMatchers(HttpMethod.PATCH, "/api/questions/*/review")
						.hasAnyRole("FORMADOR", "ADMINISTRADOR")
					.requestMatchers(HttpMethod.POST, "/api/questions", "/api/questions/").hasRole("FORMADOR")
					.requestMatchers("/api/syllabi/**", "/api/syllabus-items/**").hasRole("FORMADOR")
					.requestMatchers("/api/dashboard/**").hasRole("FORMADOR")
					.requestMatchers("/api/auth/api-tokens", "/api/auth/api-tokens/**").authenticated()
					.requestMatchers("/api/auth/mcp-config").authenticated()
					.requestMatchers("/api/auth/me", "/api/auth/me/**").authenticated()
					.anyRequest().authenticated();
			})
			.oauth2ResourceServer(oauth -> oauth
				.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
				.authenticationEntryPoint(authHandlers)
				.accessDeniedHandler(authHandlers))
			.exceptionHandling(ex -> ex
				.authenticationEntryPoint(authHandlers)
				.accessDeniedHandler(authHandlers))
			.addFilterAfter(opositorApiTokenFilter, AuthorizationFilter.class);
		return http.build();
	}
}

