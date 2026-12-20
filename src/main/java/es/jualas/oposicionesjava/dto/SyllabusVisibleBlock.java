package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record SyllabusVisibleBlock(
		@JsonProperty("syllabus_id") Integer syllabusId,
		@JsonProperty("syllabus_title") String syllabusTitle,
		List<SyllabusVisibleItemOut> items) {
}
