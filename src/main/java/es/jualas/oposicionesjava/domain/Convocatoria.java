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

@Entity
@Table(name = "convocatorias")
public class Convocatoria {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "track_id", nullable = false)
	private ExamTrack track;

	@Column(nullable = false, unique = true, length = 120)
	private String code;

	@Column(nullable = false, length = 300)
	private String title;

	@Column(nullable = false)
	private Integer year;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 40)
	private ConvocatoriaTurn turn;

	@Column
	private Integer seats;

	@Column(name = "boe_id", length = 64)
	private String boeId;

	@Column(name = "boe_url", length = 500)
	private String boeUrl;

	@Column(name = "portal_url", length = 500)
	private String portalUrl;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 40)
	private ConvocatoriaPhase phase;

	@Column(name = "is_published", nullable = false)
	private boolean published;

	@Column(name = "created_at", nullable = false)
	private LocalDateTime createdAt;

	@Column(name = "updated_at", nullable = false)
	private LocalDateTime updatedAt;

	protected Convocatoria() {
	}

	public static Convocatoria create(
			ExamTrack track,
			String code,
			String title,
			Integer year,
			ConvocatoriaTurn turn,
			Integer seats,
			String boeId,
			String boeUrl,
			String portalUrl,
			ConvocatoriaPhase phase,
			boolean published) {
		Convocatoria c = new Convocatoria();
		LocalDateTime now = LocalDateTime.now();
		c.track = track;
		c.code = code;
		c.title = title;
		c.year = year;
		c.turn = turn == null ? ConvocatoriaTurn.libre : turn;
		c.seats = seats;
		c.boeId = boeId;
		c.boeUrl = boeUrl;
		c.portalUrl = portalUrl;
		c.phase = phase == null ? ConvocatoriaPhase.anunciada : phase;
		c.published = published;
		c.createdAt = now;
		c.updatedAt = now;
		return c;
	}

	public void touch() {
		this.updatedAt = LocalDateTime.now();
	}

	public void setTitle(String title) {
		this.title = title;
	}

	public void setYear(Integer year) {
		this.year = year;
	}

	public void setTurn(ConvocatoriaTurn turn) {
		this.turn = turn;
	}

	public void setSeats(Integer seats) {
		this.seats = seats;
	}

	public void setBoeId(String boeId) {
		this.boeId = boeId;
	}

	public void setBoeUrl(String boeUrl) {
		this.boeUrl = boeUrl;
	}

	public void setPortalUrl(String portalUrl) {
		this.portalUrl = portalUrl;
	}

	public void setPhase(ConvocatoriaPhase phase) {
		this.phase = phase;
	}

	public void setPublished(boolean published) {
		this.published = published;
	}

	public Integer getId() {
		return id;
	}

	public ExamTrack getTrack() {
		return track;
	}

	public String getCode() {
		return code;
	}

	public String getTitle() {
		return title;
	}

	public Integer getYear() {
		return year;
	}

	public ConvocatoriaTurn getTurn() {
		return turn;
	}

	public Integer getSeats() {
		return seats;
	}

	public String getBoeId() {
		return boeId;
	}

	public String getBoeUrl() {
		return boeUrl;
	}

	public String getPortalUrl() {
		return portalUrl;
	}

	public ConvocatoriaPhase getPhase() {
		return phase;
	}

	public boolean isPublished() {
		return published;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}

	public LocalDateTime getUpdatedAt() {
		return updatedAt;
	}
}
