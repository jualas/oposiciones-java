package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Tema del temario vigente de una oposición, con las preguntas que ya se pueden practicar. */
public record TrackTopicOut(
		String uid,
		String block,
		Integer number,
		String title,
		@JsonProperty("practice_questions") long practiceQuestions) {
}
