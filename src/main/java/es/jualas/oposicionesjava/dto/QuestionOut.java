package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.Question;
import es.jualas.oposicionesjava.domain.QuestionSource;
import java.util.List;

public record QuestionOut(
		Integer id,
		String text,
		List<String> options,
		@JsonProperty("correct_index") int correctIndex,
		@JsonProperty("article_ref") String articleRef,
		QuestionSource source,
		@JsonProperty("pending_review") boolean pendingReview,
		@JsonProperty("group_id") Integer groupId,
		@JsonProperty("track_id") Integer trackId,
		@JsonProperty("syllabus_uid") String syllabusUid,
		@JsonProperty("syllabus_title") String syllabusTitle,
		@JsonProperty("exam_label") String examLabel,
		@JsonProperty("source_quote") String sourceQuote,
		String explanation,
		@JsonProperty("source_url") String sourceUrl,
		@JsonProperty("review_note") String reviewNote,
		boolean discarded) {

	public static QuestionOut from(Question question, String syllabusTitle) {
		return new QuestionOut(
			question.getId(),
			question.getText(),
			question.getOptions() == null ? List.of() : List.copyOf(question.getOptions()),
			question.getCorrectIndex(),
			question.getArticleRef(),
			question.getSource(),
			Boolean.TRUE.equals(question.getPendingReview()),
			question.getGroup() == null ? null : question.getGroup().getId(),
			question.getTrack() == null ? null : question.getTrack().getId(),
			question.getSyllabusUid(),
			syllabusTitle,
			question.getExamLabel(),
			question.getSourceQuote(),
			question.getExplanation(),
			question.getSourceUrl(),
			question.getReviewNote(),
			question.isDiscarded());
	}
}
