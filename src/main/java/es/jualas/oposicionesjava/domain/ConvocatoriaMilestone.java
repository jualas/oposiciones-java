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
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "convocatoria_milestones")
public class ConvocatoriaMilestone {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "convocatoria_id", nullable = false)
	private Convocatoria convocatoria;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 40)
	private MilestoneKind kind;

	@Column(nullable = false, length = 200)
	private String title;

	@Column(name = "starts_at")
	private LocalDate startsAt;

	@Column(name = "ends_at")
	private LocalDate endsAt;

	@Column(name = "is_critical", nullable = false)
	private boolean critical;

	@Column(name = "official_url", length = 500)
	private String officialUrl;

	@Column(length = 500)
	private String notes;

	@Column(name = "sort_order", nullable = false)
	private int sortOrder;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	protected ConvocatoriaMilestone() {
	}

	public static ConvocatoriaMilestone create(
			Convocatoria convocatoria,
			MilestoneKind kind,
			String title,
			LocalDate startsAt,
			LocalDate endsAt,
			boolean critical,
			String officialUrl,
			String notes,
			int sortOrder) {
		ConvocatoriaMilestone m = new ConvocatoriaMilestone();
		m.convocatoria = convocatoria;
		m.kind = kind;
		m.title = title;
		m.startsAt = startsAt;
		m.endsAt = endsAt;
		m.critical = critical;
		m.officialUrl = officialUrl;
		m.notes = notes;
		m.sortOrder = sortOrder;
		m.createdAt = LocalDateTime.now();
		return m;
	}

	public LocalDate effectiveDeadline() {
		return endsAt != null ? endsAt : startsAt;
	}

	public void setKind(MilestoneKind kind) {
		this.kind = kind;
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public void setStartsAt(LocalDate startsAt) {
		this.startsAt = startsAt;
	}

	public void setEndsAt(LocalDate endsAt) {
		this.endsAt = endsAt;
	}

	public void setCritical(boolean critical) {
		this.critical = critical;
	}

	public void setOfficialUrl(String officialUrl) {
		this.officialUrl = officialUrl;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public void setSortOrder(int sortOrder) {
		this.sortOrder = sortOrder;
	}

	public Integer getId() {
		return id;
	}

	public Convocatoria getConvocatoria() {
		return convocatoria;
	}

	public MilestoneKind getKind() {
		return kind;
	}

	public String getTitle() {
		return title;
	}

	public LocalDate getStartsAt() {
		return startsAt;
	}

	public LocalDate getEndsAt() {
		return endsAt;
	}

	public boolean isCritical() {
		return critical;
	}

	public String getOfficialUrl() {
		return officialUrl;
	}

	public String getNotes() {
		return notes;
	}

	public int getSortOrder() {
		return sortOrder;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}
}
