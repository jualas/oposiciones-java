package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.Syllabus;
import java.time.LocalDateTime;

public record SyllabusOut(
		Integer id,
		@JsonProperty("group_id") Integer groupId,
		String title,
		@JsonProperty("track_id") Integer trackId,
		@JsonProperty("created_at") LocalDateTime createdAt) {

	public static SyllabusOut from(Syllabus syllabus) {
		return new SyllabusOut(
			syllabus.getId(),
			syllabus.getGroup() == null ? null : syllabus.getGroup().getId(),
			syllabus.getTitle(),
			syllabus.getTrack() == null ? null : syllabus.getTrack().getId(),
			syllabus.getCreatedAt());
	}
}
