package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.ConvocatoriaMilestone;
import es.jualas.oposicionesjava.domain.OpositorConvocatoriaStage;
import es.jualas.oposicionesjava.domain.UserConvocatoria;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record UserConvocatoriaOut(
		Integer id,
		@JsonProperty("convocatoria_id") Integer convocatoriaId,
		@JsonProperty("is_primary") boolean primary,
		OpositorConvocatoriaStage stage,
		@JsonProperty("registration_ref") String registrationRef,
		Map<String, Boolean> checklist,
		@JsonProperty("personal_notes") String personalNotes,
		ConvocatoriaOut convocatoria,
		@JsonProperty("created_at") LocalDateTime createdAt,
		@JsonProperty("updated_at") LocalDateTime updatedAt) {

	public static UserConvocatoriaOut from(
			UserConvocatoria uc,
			List<ConvocatoriaMilestone> milestones,
			LocalDate today) {
		return new UserConvocatoriaOut(
			uc.getId(),
			uc.getConvocatoria().getId(),
			uc.isPrimary(),
			uc.getStage(),
			uc.getRegistrationRef(),
			uc.getChecklist(),
			uc.getPersonalNotes(),
			ConvocatoriaOut.from(uc.getConvocatoria(), milestones, today),
			uc.getCreatedAt(),
			uc.getUpdatedAt());
	}
}
