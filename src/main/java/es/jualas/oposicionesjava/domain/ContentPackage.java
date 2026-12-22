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
@Table(name = "content_packages")
public class ContentPackage {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@Column(name = "package_id", nullable = false, unique = true, length = 80)
	private String packageId;

	@Column(name = "schema_version", nullable = false, length = 20)
	private String schemaVersion;

	@Column(name = "published_at", nullable = false)
	private LocalDateTime publishedAt;

	@Column(name = "opposition_slug", nullable = false, length = 120)
	private String oppositionSlug;

	@Column(name = "convocatoria_id", nullable = false, length = 80)
	private String convocatoriaId;

	@Column(name = "content_sha256", nullable = false, length = 64)
	private String contentSha256;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "track_id", nullable = false)
	private ExamTrack track;

	@Column(name = "imported_at", nullable = false)
	private LocalDateTime importedAt;

	protected ContentPackage() {
	}

	public static ContentPackage record(
			String packageId,
			String schemaVersion,
			LocalDateTime publishedAt,
			String oppositionSlug,
			String convocatoriaId,
			String contentSha256,
			ExamTrack track) {
		ContentPackage row = new ContentPackage();
		row.packageId = packageId;
		row.schemaVersion = schemaVersion;
		row.publishedAt = publishedAt;
		row.oppositionSlug = oppositionSlug;
		row.convocatoriaId = convocatoriaId;
		row.contentSha256 = contentSha256;
		row.track = track;
		row.importedAt = LocalDateTime.now();
		return row;
	}

	public String getPackageId() {
		return packageId;
	}

	public String getContentSha256() {
		return contentSha256;
	}

	public ExamTrack getTrack() {
		return track;
	}
}
