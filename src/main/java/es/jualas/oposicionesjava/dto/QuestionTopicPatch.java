package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;

/** {@code null} deja la pregunta sin tema. */
public record QuestionTopicPatch(@JsonProperty("syllabus_uid") @Size(min = 1, max = 80) String syllabusUid) {
}
