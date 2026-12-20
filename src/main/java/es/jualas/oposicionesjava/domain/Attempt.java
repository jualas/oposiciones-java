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
@Table(name = "attempts")
public class Attempt {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "question_id", nullable = false)
	private Question question;

	@Column(name = "selected_index", nullable = false)
	private int selectedIndex;

	@Column(name = "is_correct", nullable = false)
	private boolean correct;

	@Column(name = "convocatoria_id", length = 160)
	private String convocatoriaId;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	protected Attempt() {
	}

	public static Attempt record(User user, Question question, int selectedIndex, String convocatoriaId) {
		Attempt attempt = new Attempt();
		attempt.user = user;
		attempt.question = question;
		attempt.selectedIndex = selectedIndex;
		attempt.correct = selectedIndex == question.getCorrectIndex();
		attempt.convocatoriaId = convocatoriaId;
		attempt.createdAt = LocalDateTime.now();
		return attempt;
	}

	public Integer getId() {
		return id;
	}

	public User getUser() {
		return user;
	}

	public Question getQuestion() {
		return question;
	}

	public int getSelectedIndex() {
		return selectedIndex;
	}

	public boolean isCorrect() {
		return correct;
	}

	public String getConvocatoriaId() {
		return convocatoriaId;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}
}
