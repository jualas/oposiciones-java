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
import java.util.List;
import org.hibernate.annotations.JdbcType;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.dialect.type.PostgreSQLEnumJdbcType;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "questions")
public class Question {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Integer id;

	@Column(nullable = false, columnDefinition = "text")
	private String text;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(nullable = false, columnDefinition = "jsonb")
	private List<String> options;

	@Column(name = "correct_index", nullable = false)
	private int correctIndex;

	@Column(name = "article_ref", length = 120)
	private String articleRef;

	@Enumerated(EnumType.STRING)
	@JdbcType(PostgreSQLEnumJdbcType.class)
	@Column(nullable = false, columnDefinition = "questionsource")
	private QuestionSource source;

	@Column(name = "pending_review")
	private Boolean pendingReview;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "group_id")
	private Group group;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "track_id")
	private ExamTrack track;

	@Column(name = "package_id", length = 80)
	private String packageId;

	@Column(name = "external_id", length = 120)
	private String externalId;

	@Column(name = "syllabus_uid", length = 80)
	private String syllabusUid;

	@Column(name = "exam_label", length = 120)
	private String examLabel;

	@Column(name = "source_quote", columnDefinition = "text")
	private String sourceQuote;

	@Column(columnDefinition = "text")
	private String explanation;

	@Column(name = "source_url", length = 500)
	private String sourceUrl;

	@Column(name = "review_note", length = 200)
	private String reviewNote;

	@Column(nullable = false)
	private boolean discarded;

	@Column(name = "created_at")
	private LocalDateTime createdAt;

	protected Question() {
	}

	public static Question create(
			String text,
			List<String> options,
			int correctIndex,
			String articleRef,
			QuestionSource source,
			boolean pendingReview,
			Group group,
			ExamTrack track) {
		Question question = new Question();
		question.text = text;
		question.options = List.copyOf(options);
		question.correctIndex = correctIndex;
		question.articleRef = articleRef;
		question.source = source;
		question.pendingReview = pendingReview;
		question.group = group;
		question.track = track;
		question.createdAt = LocalDateTime.now();
		return question;
	}

	public static Question imported(
			String text,
			List<String> options,
			int correctIndex,
			String articleRef,
			QuestionSource source,
			boolean pendingReview,
			ExamTrack track,
			String packageId,
			String externalId,
			String syllabusUid) {
		Question question = create(text, options, correctIndex, articleRef, source, pendingReview, null, track);
		question.packageId = packageId;
		question.externalId = externalId;
		question.syllabusUid = syllabusUid;
		return question;
	}

	public Integer getId() {
		return id;
	}

	public String getText() {
		return text;
	}

	public List<String> getOptions() {
		return options;
	}

	public int getCorrectIndex() {
		return correctIndex;
	}

	public String getArticleRef() {
		return articleRef;
	}

	public QuestionSource getSource() {
		return source;
	}

	public Boolean getPendingReview() {
		return pendingReview;
	}

	/** Una pregunta descartada queda siempre pendiente, así nunca entra en práctica. */
	public void review(boolean pendingReview, boolean discarded) {
		this.pendingReview = pendingReview || discarded;
		this.discarded = discarded;
	}

	/** {@code null} la deja sin tema. */
	public void assignTopic(String syllabusUid) {
		this.syllabusUid = syllabusUid;
	}

	public Question withContext(
			String examLabel,
			String sourceQuote,
			String explanation,
			String sourceUrl,
			String reviewNote) {
		this.examLabel = examLabel;
		this.sourceQuote = sourceQuote;
		this.explanation = explanation;
		this.sourceUrl = sourceUrl;
		this.reviewNote = reviewNote;
		return this;
	}

	public String getExamLabel() {
		return examLabel;
	}

	public String getSourceQuote() {
		return sourceQuote;
	}

	public String getExplanation() {
		return explanation;
	}

	public String getSourceUrl() {
		return sourceUrl;
	}

	public String getReviewNote() {
		return reviewNote;
	}

	public boolean isDiscarded() {
		return discarded;
	}

	public Group getGroup() {
		return group;
	}

	public ExamTrack getTrack() {
		return track;
	}

	public String getPackageId() {
		return packageId;
	}

	public String getExternalId() {
		return externalId;
	}

	public String getSyllabusUid() {
		return syllabusUid;
	}

	public LocalDateTime getCreatedAt() {
		return createdAt;
	}
}
