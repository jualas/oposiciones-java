package es.jualas.oposicionesjava.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.Map;
import org.hibernate.annotations.JdbcType;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.dialect.type.PostgreSQLEnumJdbcType;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "exam_tracks")
public class ExamTrack {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@Column(nullable = false, unique = true, length = 120)
	private String slug;

	@Column(nullable = false, length = 300)
	private String title;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(columnDefinition = "jsonb")
	private Map<String, Object> metadata;

	@Enumerated(EnumType.STRING)
	@JdbcType(PostgreSQLEnumJdbcType.class)
	@Column(name = "administration_level", nullable = false, columnDefinition = "administrationlevel")
	private AdministrationLevel administrationLevel;

	@Column(name = "is_published", nullable = false)
	private boolean published;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	protected ExamTrack() {
	}

	public static ExamTrack create(
			String slug,
			String title,
			AdministrationLevel administrationLevel,
			boolean published,
			Map<String, Object> metadata) {
		ExamTrack track = new ExamTrack();
		track.slug = slug;
		track.title = title;
		track.administrationLevel = administrationLevel;
		track.published = published;
		track.metadata = metadata;
		track.createdAt = LocalDateTime.now();
		return track;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public void setAdministrationLevel(AdministrationLevel administrationLevel) {
		this.administrationLevel = administrationLevel;
	}

	public void setPublished(boolean published) {
		this.published = published;
	}

	public void setMetadata(Map<String, Object> metadata) {
		this.metadata = metadata;
	}

	public Integer getId() {
		return id;
	}

	public String getSlug() {
		return slug;
	}

	public String getTitle() {
		return title;
	}

	public Map<String, Object> getMetadata() {
		return metadata;
	}

	public AdministrationLevel getAdministrationLevel() {
		return administrationLevel;
	}

	public boolean isPublished() {
		return published;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}
}
