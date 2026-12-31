package es.jualas.oposicionesjava.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "user_convocatorias")
public class UserConvocatoria {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "convocatoria_id", nullable = false)
	private Convocatoria convocatoria;

	@Column(name = "is_primary", nullable = false)
	private boolean primary;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 40)
	private OpositorConvocatoriaStage stage;

	@Column(name = "registration_ref", length = 120)
	private String registrationRef;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(nullable = false, columnDefinition = "jsonb")
	private Map<String, Boolean> checklist;

	@Column(name = "personal_notes", columnDefinition = "text")
	private String personalNotes;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	protected UserConvocatoria() {
	}

	public static UserConvocatoria create(
			User user,
			Convocatoria convocatoria,
			boolean primary,
			OpositorConvocatoriaStage stage,
			String registrationRef,
			Map<String, Boolean> checklist,
			String personalNotes) {
		UserConvocatoria uc = new UserConvocatoria();
		LocalDateTime now = LocalDateTime.now();
		uc.user = user;
		uc.convocatoria = convocatoria;
		uc.primary = primary;
		uc.stage = stage == null ? OpositorConvocatoriaStage.preparando : stage;
		uc.registrationRef = registrationRef;
		uc.checklist = checklist == null ? new LinkedHashMap<>() : new LinkedHashMap<>(checklist);
		uc.personalNotes = personalNotes;
		uc.createdAt = now;
		uc.updatedAt = now;
		return uc;
	}

	public void touch() {
		this.updatedAt = LocalDateTime.now();
	}

	public void setPrimary(boolean primary) {
		this.primary = primary;
	}

	public void setStage(OpositorConvocatoriaStage stage) {
		this.stage = stage;
	}

	public void setRegistrationRef(String registrationRef) {
		this.registrationRef = registrationRef;
	}

	public void setChecklist(Map<String, Boolean> checklist) {
		this.checklist = checklist == null ? new LinkedHashMap<>() : new LinkedHashMap<>(checklist);
	}

	public void setPersonalNotes(String personalNotes) {
		this.personalNotes = personalNotes;
	}

	public Integer getId() {
		return id;
	}

	public User getUser() {
		return user;
	}

	public Convocatoria getConvocatoria() {
		return convocatoria;
	}

	public boolean isPrimary() {
		return primary;
	}

	public OpositorConvocatoriaStage getStage() {
		return stage;
	}

	public String getRegistrationRef() {
		return registrationRef;
	}

	public Map<String, Boolean> getChecklist() {
		return checklist == null ? Map.of() : checklist;
	}

	public String getPersonalNotes() {
		return personalNotes;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}
}
