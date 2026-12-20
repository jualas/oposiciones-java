package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.UserConvocatoriaEvent;
import java.time.LocalDateTime;

public record UserConvocatoriaEventOut(
		Integer id,
		@JsonProperty("user_id") Integer userId,
		@JsonProperty("previous_convocatoria_id") String previousConvocatoriaId,
		@JsonProperty("new_convocatoria_id") String newConvocatoriaId,
		String source,
		@JsonProperty("recorded_at") LocalDateTime recordedAt) {

	public static UserConvocatoriaEventOut from(UserConvocatoriaEvent event) {
		return new UserConvocatoriaEventOut(
			event.getId(),
			event.getUser().getId(),
			event.getPreviousConvocatoriaId(),
			event.getNewConvocatoriaId(),
			event.getSource(),
			event.getRecordedAt());
	}
}
