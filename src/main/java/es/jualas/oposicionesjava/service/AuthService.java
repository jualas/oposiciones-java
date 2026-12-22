package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.domain.UserConvocatoriaEvent;
import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.dto.RefreshTokenRequest;
import es.jualas.oposicionesjava.dto.TokenResponse;
import es.jualas.oposicionesjava.dto.UserConvocatoriaEventOut;
import es.jualas.oposicionesjava.dto.UserConvocatoriaPatch;
import es.jualas.oposicionesjava.dto.UserCreateRequest;
import es.jualas.oposicionesjava.dto.UserOut;
import es.jualas.oposicionesjava.repository.UserConvocatoriaEventRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

	private final UserRepository users;
	private final UserConvocatoriaEventRepository convocatoriaEvents;
	private final PasswordEncoder passwords;
	private final TokenService tokens;
	private final RefreshTokenService refreshTokens;
	private final LoginAttemptLimiter loginAttempts;

	public AuthService(
			UserRepository users,
			UserConvocatoriaEventRepository convocatoriaEvents,
			PasswordEncoder passwords,
			TokenService tokens,
			RefreshTokenService refreshTokens,
			LoginAttemptLimiter loginAttempts) {
		this.users = users;
		this.convocatoriaEvents = convocatoriaEvents;
		this.passwords = passwords;
		this.tokens = tokens;
		this.refreshTokens = refreshTokens;
		this.loginAttempts = loginAttempts;
	}

	@Transactional
	public UserOut register(UserCreateRequest request) {
		if (request.role() != UserRole.opositor) {
			throw new RegistrationRoleNotAllowedException();
		}
		if (users.existsByEmail(request.email())) {
			throw new EmailAlreadyRegisteredException();
		}
		User user = User.newOpositor(
			request.email(),
			passwords.encode(request.password()),
			request.fullName());
		users.save(user);
		applyConvocatoria(user, request.convocatoriaId(), "register");
		return UserOut.from(user);
	}

	@Transactional
	public TokenResponse login(UserCreateRequest request) {
		return login(request, "unknown");
	}

	@Transactional
	public TokenResponse login(UserCreateRequest request, String clientKey) {
		loginAttempts.check(clientKey);
		User user = users.findByEmail(request.email()).orElse(null);
		if (user == null || !passwords.matches(request.password(), user.getHashedPassword())) {
			loginAttempts.recordFailure(clientKey);
			throw new InvalidCredentialsException();
		}
		if (!user.isActive()) {
			throw new InactiveUserException();
		}
		loginAttempts.reset(clientKey);
		String access = tokens.createAccessToken(user);
		String refresh = refreshTokens.issue(user);
		return TokenResponse.bearer(access, tokens.accessTokenTtlSeconds(), refresh);
	}

	@Transactional(noRollbackFor = InvalidCredentialsException.class)
	public TokenResponse refresh(RefreshTokenRequest request, String clientKey) {
		loginAttempts.check(clientKey);
		try {
			RefreshTokenService.RotatedSession rotated = refreshTokens.rotate(request.refreshToken());
			loginAttempts.reset(clientKey);
			String access = tokens.createAccessToken(rotated.user());
			return TokenResponse.bearer(access, tokens.accessTokenTtlSeconds(), rotated.refreshToken());
		}
		catch (InvalidCredentialsException ex) {
			loginAttempts.recordFailure(clientKey);
			throw ex;
		}
	}

	@Transactional
	public void logout(RefreshTokenRequest request) {
		refreshTokens.revoke(request.refreshToken());
	}

	@Transactional(readOnly = true)
	public UserOut me(Integer userId) {
		return UserOut.from(requireActiveUser(userId));
	}

	@Transactional
	public UserOut patchConvocatoria(Integer userId, UserConvocatoriaPatch patch) {
		User user = requireActiveUser(userId);
		if (!user.isOpositor()) {
			throw new NotOpositorException("Solo opositores declaran convocatoria");
		}
		applyConvocatoria(user, patch.convocatoriaId(), "self");
		return UserOut.from(user);
	}

	@Transactional(readOnly = true)
	public List<UserConvocatoriaEventOut> convocatoriaHistory(Integer userId) {
		User user = requireActiveUser(userId);
		if (!user.isOpositor()) {
			throw new NotOpositorException("Historial de convocatoria solo aplica a opositores");
		}
		return convocatoriaEvents.findByUserOrderByRecordedAtDesc(user)
			.stream()
			.map(UserConvocatoriaEventOut::from)
			.toList();
	}

	private User requireActiveUser(Integer userId) {
		User user = users.findById(userId).orElseThrow(UserNotValidException::new);
		if (!user.isActive()) {
			throw new UserNotValidException();
		}
		return user;
	}

	private void applyConvocatoria(User user, String newId, String source) {
		String previous = user.getConvocatoriaId();
		if (!user.applyConvocatoria(newId)) {
			return;
		}
		convocatoriaEvents.save(UserConvocatoriaEvent.record(user, previous, newId, source));
	}
}

