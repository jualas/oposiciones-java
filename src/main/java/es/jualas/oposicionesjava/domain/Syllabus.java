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
@Table(name = "syllabi")
public class Syllabus {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "group_id", nullable = false)
	private Group group;

	@Column(nullable = false, length = 300)
	private String title;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "track_id")
	private ExamTrack track;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	protected Syllabus() {
	}

	public static Syllabus create(Group group, String title, ExamTrack track) {
		Syllabus syllabus = new Syllabus();
		syllabus.group = group;
		syllabus.title = title;
		syllabus.track = track;
		syllabus.createdAt = LocalDateTime.now();
		return syllabus;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public void setTrack(ExamTrack track) {
		this.track = track;
	}

	public Integer getId() {
		return id;
	}

	public Group getGroup() {
		return group;
	}

	public String getTitle() {
		return title;
	}

	public ExamTrack getTrack() {
		return track;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}
}
