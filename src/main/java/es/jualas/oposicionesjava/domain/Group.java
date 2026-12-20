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
@Table(name = "groups")
public class Group {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@Column(nullable = false, length = 200)
	private String name;

	private String description;

	@Column(name = "syllabus_label", length = 200)
	private String syllabusLabel;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "track_id")
	private ExamTrack track;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "owner_id", nullable = false)
	private User owner;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	protected Group() {
	}

	public static Group create(String name, String description, String syllabusLabel, ExamTrack track, User owner) {
		Group group = new Group();
		group.name = name;
		group.description = description;
		group.syllabusLabel = syllabusLabel;
		group.track = track;
		group.owner = owner;
		group.createdAt = LocalDateTime.now();
		return group;
	}

	public void rename(String name) {
		this.name = name;
	}

	public void setDescription(String description) {
		this.description = description;
	}

	public void setSyllabusLabel(String syllabusLabel) {
		this.syllabusLabel = syllabusLabel;
	}

	public void setTrack(ExamTrack track) {
		this.track = track;
	}

	public Integer getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public String getSyllabusLabel() {
		return syllabusLabel;
	}

	public ExamTrack getTrack() {
		return track;
	}

	public User getOwner() {
		return owner;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}
}
