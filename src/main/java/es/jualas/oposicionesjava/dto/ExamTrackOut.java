package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.AdministrationLevel;
import es.jualas.oposicionesjava.domain.ExamTrack;
import java.time.LocalDateTime;
import java.util.Map;

public record ExamTrackOut(
		Integer id,
		String slug,
		String title,
		@JsonProperty("administration_level") AdministrationLevel administrationLevel,
		@JsonProperty("is_published") boolean published,
		@JsonProperty("profile_metadata") Map<String, Object> profileMetadata,
		@JsonProperty("created_at") LocalDateTime createdAt) {

	public static ExamTrackOut from(ExamTrack track) {
		return new ExamTrackOut(
			track.getId(),
			track.getSlug(),
			track.getTitle(),
			track.getAdministrationLevel(),
			track.isPublished(),
			track.getMetadata(),
			track.getCreatedAt());
	}
}
