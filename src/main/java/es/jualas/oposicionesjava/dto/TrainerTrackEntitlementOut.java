package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.TrainerTrackEntitlement;
import java.time.LocalDateTime;

public record TrainerTrackEntitlementOut(
		Integer id,
		@JsonProperty("trainer_id") Integer trainerId,
		@JsonProperty("track_id") Integer trackId,
		@JsonProperty("granted_at") LocalDateTime grantedAt) {

	public static TrainerTrackEntitlementOut from(TrainerTrackEntitlement entitlement) {
		return new TrainerTrackEntitlementOut(
			entitlement.getId(),
			entitlement.getTrainer() == null ? null : entitlement.getTrainer().getId(),
			entitlement.getTrack() == null ? null : entitlement.getTrack().getId(),
			entitlement.getGrantedAt());
	}
}
