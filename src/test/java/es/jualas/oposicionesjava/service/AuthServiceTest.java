package es.jualas.oposicionesjava.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import es.jualas.oposicionesjava.config.McpProperties;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.dto.TokenResponse;
import es.jualas.oposicionesjava.dto.UserCreateRequest;
import es.jualas.oposicionesjava.dto.UserOut;
import es.jualas.oposicionesjava.repository.UserConvocatoriaEventRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

	@Mock
	UserRepository users;

	@Mock
	UserConvocatoriaEventRepository events;

	@Mock
	PasswordEncoder passwords;

	@Mock
	TokenService tokens;

	@Mock
	RefreshTokenService refreshTokens;

	LoginAttemptLimiter limiter;

	AuthService auth;

	@BeforeEach
	void setUp() {
		limiter = new LoginAttemptLimiter();
		auth = new AuthService(users, events, passwords, tokens, refreshTokens, limiter, new McpProperties(null));
	}

	@Test
	void registerCreatesOpositorAndHashesPassword() {
		when(users.existsByEmail("nuevo@example.com")).thenReturn(false);
		when(passwords.encode("DemoNueva2024!")).thenReturn("hash");
		when(users.save(any(User.class))).thenAnswer(invocation -> {
			User user = invocation.getArgument(0);
			ReflectionTestUtils.setField(user, "id", 42);
			return user;
		});

		UserOut out = auth.register(new UserCreateRequest(
			"nuevo@example.com", "DemoNueva2024!", "Nueva", UserRole.opositor, null));

		assertThat(out.email()).isEqualTo("nuevo@example.com");
		assertThat(out.role()).isEqualTo(UserRole.opositor);
		assertThat(out.active()).isTrue();
		verify(passwords).encode("DemoNueva2024!");
	}

	@Test
	void registerRejectsNonOpositorRole() {
		assertThatThrownBy(() -> auth.register(new UserCreateRequest(
			"formador2@example.com", "DemoFormador2024!", null, UserRole.formador, null)))
			.isInstanceOf(RegistrationRoleNotAllowedException.class);
		verify(users, never()).save(any());
	}

	@Test
	void registerRejectsDuplicateEmail() {
		when(users.existsByEmail("opositor@example.com")).thenReturn(true);
		assertThatThrownBy(() -> auth.register(new UserCreateRequest(
			"opositor@example.com", "DemoOpositor2024!", null, null, null)))
			.isInstanceOf(EmailAlreadyRegisteredException.class);
	}

	@Test
	void loginReturnsBearerToken() {
		User user = User.newOpositor("opositor@example.com", "hash", "Opositor demo");
		ReflectionTestUtils.setField(user, "id", 2);
		when(users.findByEmail("opositor@example.com")).thenReturn(Optional.of(user));
		when(passwords.matches("DemoOpositor2024!", "hash")).thenReturn(true);
		when(tokens.createAccessToken(user)).thenReturn("jwt-demo");
		when(tokens.accessTokenTtlSeconds()).thenReturn(3600L);
		when(refreshTokens.issue(user)).thenReturn("opo_rt_demo1234567890");

		TokenResponse token = auth.login(
			new UserCreateRequest("opositor@example.com", "DemoOpositor2024!", null, null, null),
			"127.0.0.1");

		assertThat(token.accessToken()).isEqualTo("jwt-demo");
		assertThat(token.tokenType()).isEqualTo("bearer");
		assertThat(token.expiresIn()).isEqualTo(3600L);
		assertThat(token.refreshToken()).isEqualTo("opo_rt_demo1234567890");
	}

	@Test
	void loginRejectsBadPassword() {
		User user = User.newOpositor("opositor@example.com", "hash", "Opositor demo");
		when(users.findByEmail("opositor@example.com")).thenReturn(Optional.of(user));
		when(passwords.matches("wrong-password", "hash")).thenReturn(false);

		assertThatThrownBy(() -> auth.login(
			new UserCreateRequest("opositor@example.com", "wrong-password", null, null, null),
			"127.0.0.1"))
			.isInstanceOf(InvalidCredentialsException.class);
	}
}
