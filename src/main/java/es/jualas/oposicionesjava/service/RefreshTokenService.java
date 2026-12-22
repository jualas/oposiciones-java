package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.config.JwtProperties;
import es.jualas.oposicionesjava.domain.RefreshToken;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.repository.RefreshTokenRepository;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RefreshTokenService {

	public static final String TOKEN_PREFIX = "opo_rt_";
	private static final int SECRET_BYTES = 32;

	private final SecureRandom random = new SecureRandom();
	private final RefreshTokenRepository tokens;
	private final JwtProperties properties;

	public RefreshTokenService(RefreshTokenRepository tokens, JwtProperties properties) {
		this.tokens = tokens;
		this.properties = properties;
	}

	public record RotatedSession(User user, String refreshToken) {
	}

	@Transactional
	public String issue(User user) {
		return issueInFamily(user, UUID.randomUUID().toString().replace("-", ""));
	}

	@Transactional(noRollbackFor = InvalidCredentialsException.class)
	public RotatedSession rotate(String rawRefreshToken) {
		if (rawRefreshToken == null || !rawRefreshToken.startsWith(TOKEN_PREFIX)) {
			throw new InvalidCredentialsException();
		}
		String hash = ApiTokenService.sha256Hex(rawRefreshToken);
		RefreshToken current = tokens.findByTokenHashWithUser(hash).orElseThrow(InvalidCredentialsException::new);
		LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

		if (current.isRotated() || current.isRevoked()) {
			// Detección de reutilización: revocar toda la familia sin rollback.
			tokens.revokeFamily(current.getFamilyId(), now);
			throw new InvalidCredentialsException();
		}
		if (current.isExpiredAt(now) || !current.getUser().isActive()) {
			current.revoke(now);
			tokens.save(current);
			throw new InvalidCredentialsException();
		}

		current.markRotated(now);
		tokens.save(current);
		String next = issueInFamily(current.getUser(), current.getFamilyId());
		return new RotatedSession(current.getUser(), next);
	}

	@Transactional(propagation = Propagation.REQUIRED)
	public void revoke(String rawRefreshToken) {
		if (rawRefreshToken == null || !rawRefreshToken.startsWith(TOKEN_PREFIX)) {
			return;
		}
		String hash = ApiTokenService.sha256Hex(rawRefreshToken);
		tokens.findByTokenHashWithUser(hash).ifPresent(
			token -> tokens.revokeFamily(token.getFamilyId(), LocalDateTime.now(ZoneOffset.UTC)));
	}

	private String issueInFamily(User user, String familyId) {
		byte[] bytes = new byte[SECRET_BYTES];
		random.nextBytes(bytes);
		String raw = TOKEN_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
		LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
		LocalDateTime expiresAt = now.plusDays(properties.refreshExpirationDays());
		tokens.save(RefreshToken.issue(user, familyId, ApiTokenService.sha256Hex(raw), now, expiresAt));
		return raw;
	}
}
