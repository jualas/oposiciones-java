package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.ApiToken;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.dto.ApiTokenCreateRequest;
import es.jualas.oposicionesjava.dto.ApiTokenCreatedOut;
import es.jualas.oposicionesjava.dto.ApiTokenOut;
import es.jualas.oposicionesjava.repository.ApiTokenRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ApiTokenService {

	public static final String TOKEN_PREFIX = "opo_pat_";
	static final int MAX_ACTIVE_TOKENS = 10;
	private static final int SECRET_BYTES = 32;
	private static final int DISPLAY_PREFIX_LENGTH = 14;

	private final SecureRandom random = new SecureRandom();
	private final UserRepository users;
	private final ApiTokenRepository tokens;
	private final ApiTokenRateLimiter rateLimiter;

	public ApiTokenService(
			UserRepository users,
			ApiTokenRepository tokens,
			ApiTokenRateLimiter rateLimiter) {
		this.users = users;
		this.tokens = tokens;
		this.rateLimiter = rateLimiter;
	}

	public static boolean isPersonalApiToken(String rawToken) {
		return rawToken != null && rawToken.startsWith(TOKEN_PREFIX);
	}

	@Transactional(readOnly = true)
	public List<ApiTokenOut> listMine(Integer userId) {
		User user = requireTokenCapableUser(userId);
		return tokens.findByUser_IdOrderByCreatedAtDescIdDesc(user.getId())
			.stream()
			.map(ApiTokenOut::from)
			.toList();
	}

	@Transactional
	public ApiTokenCreatedOut create(Integer userId, ApiTokenCreateRequest request) {
		User user = requireTokenCapableUser(userId);
		rateLimiter.checkAndRecordCreate(user.getId());
		LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
		if (tokens.countActiveByUserId(user.getId(), now) >= MAX_ACTIVE_TOKENS) {
			throw new ApiTokenLimitExceededException();
		}
		String rawToken = generateRawToken();
		String prefix = rawToken.substring(0, Math.min(DISPLAY_PREFIX_LENGTH, rawToken.length()));
		String hash = sha256Hex(rawToken);
		String scope = user.getRole().name();
		LocalDateTime expiresAt = now.plusDays(request.expiresInDays());

		ApiToken saved = tokens.save(ApiToken.issue(user, request.name(), prefix, hash, scope, now, expiresAt));
		return ApiTokenCreatedOut.from(saved, rawToken);
	}

	@Transactional
	public void revoke(Integer userId, Integer tokenId) {
		User user = requireTokenCapableUser(userId);
		ApiToken token = tokens.findByIdAndUser_Id(tokenId, user.getId())
			.orElseThrow(ApiTokenNotFoundException::new);
		token.revoke(LocalDateTime.now(ZoneOffset.UTC));
		tokens.save(token);
	}

	@Transactional
	public Optional<Jwt> authenticate(String rawToken) {
		if (!isPersonalApiToken(rawToken) || rawToken.length() < TOKEN_PREFIX.length() + 16) {
			return Optional.empty();
		}
		String hash = sha256Hex(rawToken);
		ApiToken token = tokens.findByTokenHashWithUser(hash).orElse(null);
		if (token == null) {
			return Optional.empty();
		}
		LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
		User user = token.getUser();
		if (token.isRevoked() || token.isExpiredAt(now) || !user.isActive()) {
			return Optional.empty();
		}
		if (user.getRole() != UserRole.administrador && user.getRole() != UserRole.formador) {
			return Optional.empty();
		}
		if (!user.getRole().name().equals(token.getScope())) {
			return Optional.empty();
		}
		if (token.getLastUsedAt() == null || token.getLastUsedAt().isBefore(now.minusSeconds(60))) {
			token.markUsed(now);
			tokens.save(token);
		}
		Jwt jwt = new Jwt(
			token.getTokenPrefix(),
			token.getCreatedAt().toInstant(ZoneOffset.UTC),
			token.getExpiresAt().toInstant(ZoneOffset.UTC),
			Map.of("alg", "SHA256-PAT", "typ", "PAT"),
			Map.of(
				"sub", user.getEmail(),
				"uid", user.getId(),
				"role", user.getRole().name(),
				"scope", token.getScope(),
				"auth_method", "api_token",
				"token_id", token.getId()));
		return Optional.of(jwt);
	}

	private User requireTokenCapableUser(Integer userId) {
		User user = ActiveUsers.require(users, userId);
		if (user.getRole() != UserRole.administrador && user.getRole() != UserRole.formador) {
			throw new ApiTokenManagementForbiddenException(
				"Solo administradores y formadores pueden gestionar tokens de API");
		}
		return user;
	}

	private String generateRawToken() {
		byte[] bytes = new byte[SECRET_BYTES];
		random.nextBytes(bytes);
		return TOKEN_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	static String sha256Hex(String value) {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] hashed = digest.digest(value.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(hashed);
		}
		catch (NoSuchAlgorithmException ex) {
			throw new IllegalStateException("SHA-256 no disponible", ex);
		}
	}
}
