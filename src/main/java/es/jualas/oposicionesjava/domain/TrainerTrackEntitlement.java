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
@Table(name = "trainer_track_entitlements", uniqueConstraints = @UniqueConstraint(
		name = "uq_trainer_track_entitlement",
		columnNames = { "trainer_id", "track_id" }))
public class TrainerTrackEntitlement {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "trainer_id", nullable = false)
	private User trainer;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "track_id", nullable = false)
	private ExamTrack track;

	@Column(name = "granted_at")
	private LocalDateTime grantedAt;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "granted_by_id")
	private User grantedBy;

	protected TrainerTrackEntitlement() {
	}

	public static TrainerTrackEntitlement grant(User trainer, ExamTrack track, User grantedBy) {
		TrainerTrackEntitlement entitlement = new TrainerTrackEntitlement();
		entitlement.trainer = trainer;
		entitlement.track = track;
		entitlement.grantedBy = grantedBy;
		entitlement.grantedAt = LocalDateTime.now();
		return entitlement;
	}

	public Integer getId() {
		return id;
	}

	public User getTrainer() {
		return trainer;
	}

	public ExamTrack getTrack() {
		return track;
	}

	public LocalDateTime getGrantedAt() {
		return grantedAt;
	}

	public User getGrantedBy() {
		return grantedBy;
	}
}
