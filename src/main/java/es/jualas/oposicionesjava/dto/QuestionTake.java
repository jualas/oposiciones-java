package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.Question;
import java.util.List;

public record QuestionTake(
		Integer id,
		String text,
		List<String> options,
		@JsonProperty("article_ref") String articleRef) {

	public static QuestionTake from(Question question) {
		return new QuestionTake(
			question.getId(),
			question.getText(),
			question.getOptions() == null ? List.of() : List.copyOf(question.getOptions()),
			question.getArticleRef());
	}
}
