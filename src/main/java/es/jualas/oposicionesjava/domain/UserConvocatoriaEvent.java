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
@Table(name = "user_convocatoria_events")
public class UserConvocatoriaEvent {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@Column(name = "previous_convocatoria_id", length = 160)
	private String previousConvocatoriaId;

	@Column(name = "new_convocatoria_id", length = 160)
	private String newConvocatoriaId;

	@Column(nullable = false, length = 32)
	private String source;

	@Column(name = "recorded_at", nullable = false)
	private LocalDateTime recordedAt;

	protected UserConvocatoriaEvent() {
	}

	public static UserConvocatoriaEvent record(User user, String previousId, String newId, String source) {
		UserConvocatoriaEvent event = new UserConvocatoriaEvent();
		event.user = user;
		event.previousConvocatoriaId = previousId;
		event.newConvocatoriaId = newId;
		event.source = source == null || source.isBlank() ? "self" : source.substring(0, Math.min(source.length(), 32));
		event.recordedAt = LocalDateTime.now();
		return event;
	}

	public Integer getId() {
		return id;
	}

	public User getUser() {
		return user;
	}

	public String getPreviousConvocatoriaId() {
		return previousConvocatoriaId;
	}

	public String getNewConvocatoriaId() {
		return newConvocatoriaId;
	}

	public String getSource() {
		return source;
	}

	public LocalDateTime getRecordedAt() {
		return recordedAt;
	}
}
