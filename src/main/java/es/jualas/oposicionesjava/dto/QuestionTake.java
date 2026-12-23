package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.Question;
import es.jualas.oposicionesjava.domain.QuestionSource;
import java.util.List;

public record QuestionTake(
		Integer id,
		String text,
		List<String> options,
		@JsonProperty("article_ref") String articleRef,
		QuestionSource source,
		@JsonProperty("exam_label") String examLabel) {

	public static QuestionTake from(Question question) {
		return new QuestionTake(
			question.getId(),
			question.getText(),
			question.getOptions() == null ? List.of() : List.copyOf(question.getOptions()),
			question.getArticleRef(),
			question.getSource(),
			question.getExamLabel());
	}
}
