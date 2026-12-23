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
@Table(name = "refresh_tokens")
public class RefreshToken {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@Column(name = "family_id", nullable = false, length = 64)
	private String familyId;

	@Column(name = "token_hash", nullable = false, unique = true, length = 64)
	private String tokenHash;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "expires_at", nullable = false)
	private LocalDateTime expiresAt;

	@Column(name = "rotated_at")
	private LocalDateTime rotatedAt;

	@Column(name = "revoked_at")
	private LocalDateTime revokedAt;

	protected RefreshToken() {
	}

	public static RefreshToken issue(
			User user,
			String familyId,
			String tokenHash,
			LocalDateTime createdAt,
			LocalDateTime expiresAt) {
		RefreshToken token = new RefreshToken();
		token.user = user;
		token.familyId = familyId;
		token.tokenHash = tokenHash;
		token.createdAt = createdAt;
		token.expiresAt = expiresAt;
		return token;
	}

	public boolean isRotated() {
		return rotatedAt != null;
	}

	public boolean isRevoked() {
		return revokedAt != null;
	}

	public boolean isExpiredAt(LocalDateTime now) {
		return !expiresAt.isAfter(now);
	}

	public void markRotated(LocalDateTime when) {
		this.rotatedAt = when;
	}

	public void revoke(LocalDateTime when) {
		if (this.revokedAt == null) {
			this.revokedAt = when;
		}
	}

	public Integer getId() {
		return id;
	}

	public User getUser() {
		return user;
	}

	public String getFamilyId() {
		return familyId;
	}

	public String getTokenHash() {
		return tokenHash;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public LocalDateTime getExpiresAt() {
		return expiresAt;
	}

	public LocalDateTime getRotatedAt() {
		return rotatedAt;
	}

	public LocalDateTime getRevokedAt() {
		return revokedAt;
	}
}
