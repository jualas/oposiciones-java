package es.jualas.oposicionesjava.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "api_tokens")
public class ApiToken {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@Column(nullable = false, length = 120)
	private String name;

	@Column(name = "token_prefix", nullable = false, length = 16)
	private String tokenPrefix;

	@Column(name = "token_hash", nullable = false, unique = true, length = 64)
	private String tokenHash;

	@Column(nullable = false, length = 64)
	private String scope;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "expires_at", nullable = false)
	private LocalDateTime expiresAt;

	@Column(name = "revoked_at")
	private LocalDateTime revokedAt;

	@Column(name = "last_used_at")
	private LocalDateTime lastUsedAt;

	protected ApiToken() {
	}

	public static ApiToken issue(
			User user,
			String name,
			String tokenPrefix,
			String tokenHash,
			String scope,
			LocalDateTime createdAt,
			LocalDateTime expiresAt) {
		ApiToken token = new ApiToken();
		token.user = user;
		token.name = name;
		token.tokenPrefix = tokenPrefix;
		token.tokenHash = tokenHash;
		token.scope = scope;
		token.createdAt = createdAt;
		token.expiresAt = expiresAt;
		return token;
	}

	public boolean isRevoked() {
		return revokedAt != null;
	}

	public boolean isExpiredAt(LocalDateTime now) {
		return !expiresAt.isAfter(now);
	}

	public void revoke(LocalDateTime when) {
		if (this.revokedAt == null) {
			this.revokedAt = when;
		}
	}

	public void markUsed(LocalDateTime when) {
		this.lastUsedAt = when;
	}

	public Integer getId() {
		return id;
	}

	public User getUser() {
		return user;
	}

	public String getName() {
		return name;
	}

	public String getTokenPrefix() {
		return tokenPrefix;
	}

	public String getTokenHash() {
		return tokenHash;
	}

	public String getScope() {
		return scope;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public LocalDateTime getExpiresAt() {
		return expiresAt;
	}

	public LocalDateTime getRevokedAt() {
		return revokedAt;
	}

	public LocalDateTime getLastUsedAt() {
		return lastUsedAt;
	}
}
