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

@Entity
@Table(name = "track_syllabi")
public class TrackSyllabus {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "track_id", nullable = false)
	private ExamTrack track;

	@Column(name = "package_id", nullable = false, length = 80)
	private String packageId;

	@Column(nullable = false, length = 40)
	private String version;

	@Column(nullable = false, length = 300)
	private String title;

	protected TrackSyllabus() {
	}

	public static TrackSyllabus create(ExamTrack track, String packageId, String version, String title) {
		TrackSyllabus syllabus = new TrackSyllabus();
		syllabus.track = track;
		syllabus.packageId = packageId;
		syllabus.version = version;
		syllabus.title = title;
		return syllabus;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public void setPackageId(String packageId) {
		this.packageId = packageId;
	}

	public Integer getId() {
		return id;
	}

	public String getVersion() {
		return version;
	}

	public String getTitle() {
		return title;
	}
}
