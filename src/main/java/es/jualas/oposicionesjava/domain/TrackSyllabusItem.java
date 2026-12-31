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
@Table(name = "track_syllabus_items")
public class TrackSyllabusItem {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "syllabus_id", nullable = false)
	private TrackSyllabus syllabus;

	@Column(nullable = false, length = 80)
	private String uid;

	@Column(length = 16)
	private String block;

	private Integer number;

	@Column(nullable = false, length = 400)
	private String title;

	@Column(name = "sort_order", nullable = false)
	private int sortOrder;

	protected TrackSyllabusItem() {
	}

	public static TrackSyllabusItem create(
			TrackSyllabus syllabus,
			String uid,
			String block,
			Integer number,
			String title,
			int sortOrder) {
		TrackSyllabusItem item = new TrackSyllabusItem();
		item.syllabus = syllabus;
		item.uid = uid;
		item.block = block;
		item.number = number;
		item.title = title;
		item.sortOrder = sortOrder;
		return item;
	}

	public void replace(String block, Integer number, String title, int sortOrder) {
		this.block = block;
		this.number = number;
		this.title = title;
		this.sortOrder = sortOrder;
	}

	public String getUid() {
		return uid;
	}

	public String getBlock() {
		return block;
	}

	public Integer getNumber() {
		return number;
	}

	public String getTitle() {
		return title;
	}

	public int getSortOrder() {
		return sortOrder;
	}
}
