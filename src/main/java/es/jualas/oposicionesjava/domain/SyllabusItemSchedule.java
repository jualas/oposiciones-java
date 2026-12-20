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
@Table(name = "syllabus_item_schedules", uniqueConstraints = @UniqueConstraint(
		name = "uq_syllabus_item_schedule_item_group",
		columnNames = { "syllabus_item_id", "group_id" }))
public class SyllabusItemSchedule {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "syllabus_item_id", nullable = false)
	private SyllabusItem item;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "group_id", nullable = false)
	private Group group;

	@Column(name = "opens_at", nullable = false)
	private LocalDateTime opensAt;

	protected SyllabusItemSchedule() {
	}

	public static SyllabusItemSchedule open(SyllabusItem item, Group group, LocalDateTime opensAt) {
		SyllabusItemSchedule schedule = new SyllabusItemSchedule();
		schedule.item = item;
		schedule.group = group;
		schedule.opensAt = opensAt;
		return schedule;
	}

	public void setOpensAt(LocalDateTime opensAt) {
		this.opensAt = opensAt;
	}

	public Integer getId() {
		return id;
	}

	public SyllabusItem getItem() {
		return item;
	}

	public Group getGroup() {
		return group;
	}

	public LocalDateTime getOpensAt() {
		return opensAt;
	}
}
