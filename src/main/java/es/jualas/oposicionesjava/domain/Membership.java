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
import jakarta.persistence.UniqueConstraint;
import java.time.LocalDateTime;

@Entity
@Table(name = "memberships", uniqueConstraints = @UniqueConstraint(
		name = "uq_membership_user_group",
		columnNames = { "user_id", "group_id" }))
public class Membership {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "group_id", nullable = false)
	private Group group;

	@Column(name = "joined_at")
	private LocalDateTime joinedAt;

	protected Membership() {
	}

	public static Membership join(User user, Group group) {
		Membership membership = new Membership();
		membership.user = user;
		membership.group = group;
		membership.joinedAt = LocalDateTime.now();
		return membership;
	}

	public Integer getId() {
		return id;
	}

	public User getUser() {
		return user;
	}

	public Group getGroup() {
		return group;
	}

	public LocalDateTime getJoinedAt() {
		return joinedAt;
	}
}
