package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.Group;
import java.time.LocalDateTime;

public record GroupOut(
		Integer id,
		String name,
		String description,
		@JsonProperty("syllabus_label") String syllabusLabel,
		@JsonProperty("track_id") Integer trackId,
		@JsonProperty("owner_id") Integer ownerId,
		@JsonProperty("created_at") LocalDateTime createdAt) {

	public static GroupOut from(Group group) {
		return new GroupOut(
			group.getId(),
			group.getName(),
			group.getDescription(),
			group.getSyllabusLabel() == null ? "" : group.getSyllabusLabel(),
			group.getTrack() == null ? null : group.getTrack().getId(),
			group.getOwner().getId(),
			group.getCreatedAt());
	}
}
