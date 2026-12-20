package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.SyllabusItem;

public record SyllabusItemOut(
		Integer id,
		@JsonProperty("syllabus_id") Integer syllabusId,
		String title,
		String body,
		@JsonProperty("sort_order") int sortOrder) {

	public static SyllabusItemOut from(SyllabusItem item) {
		return new SyllabusItemOut(
			item.getId(),
			item.getSyllabus() == null ? null : item.getSyllabus().getId(),
			item.getTitle(),
			item.getBody(),
			item.getSortOrder());
	}
}
