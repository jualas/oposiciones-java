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
@Table(name = "syllabus_items")
public class SyllabusItem {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "syllabus_id", nullable = false)
	private Syllabus syllabus;

	@Column(nullable = false, length = 400)
	private String title;

	@Column(columnDefinition = "text")
	private String body;

	@Column(name = "sort_order", nullable = false)
	private int sortOrder;

	protected SyllabusItem() {
	}

	public static SyllabusItem create(Syllabus syllabus, String title, String body, int sortOrder) {
		SyllabusItem item = new SyllabusItem();
		item.syllabus = syllabus;
		item.title = title;
		item.body = body;
		item.sortOrder = sortOrder;
		return item;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public void setBody(String body) {
		this.body = body;
	}

	public void setSortOrder(int sortOrder) {
		this.sortOrder = sortOrder;
	}

	public Integer getId() {
		return id;
	}

	public Syllabus getSyllabus() {
		return syllabus;
	}

	public String getTitle() {
		return title;
	}

	public String getBody() {
		return body;
	}

	public int getSortOrder() {
		return sortOrder;
	}
}
