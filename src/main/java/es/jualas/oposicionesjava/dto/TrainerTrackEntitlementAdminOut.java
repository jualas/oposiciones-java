package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.ExamTrack;
import es.jualas.oposicionesjava.domain.TrainerTrackEntitlement;
import es.jualas.oposicionesjava.domain.User;
import java.time.LocalDateTime;

public record TrainerTrackEntitlementAdminOut(
		Integer id,
		@JsonProperty("trainer_id") Integer trainerId,
		@JsonProperty("trainer_email") String trainerEmail,
		@JsonProperty("track_id") Integer trackId,
		@JsonProperty("track_slug") String trackSlug,
		@JsonProperty("track_title") String trackTitle,
		@JsonProperty("granted_at") LocalDateTime grantedAt) {

	public static TrainerTrackEntitlementAdminOut from(TrainerTrackEntitlement entitlement) {
		User trainer = entitlement.getTrainer();
		ExamTrack track = entitlement.getTrack();
		return new TrainerTrackEntitlementAdminOut(
			entitlement.getId(),
			trainer == null ? null : trainer.getId(),
			trainer == null ? "" : trainer.getEmail(),
			track == null ? null : track.getId(),
			track == null ? "" : track.getSlug(),
			track == null ? "" : track.getTitle(),
			entitlement.getGrantedAt());
	}
}
