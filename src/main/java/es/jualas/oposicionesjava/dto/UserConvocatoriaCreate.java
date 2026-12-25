package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.OpositorConvocatoriaStage;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record UserConvocatoriaCreate(
		@JsonProperty("convocatoria_id") @NotNull Integer convocatoriaId,
		@JsonProperty("is_primary") Boolean primary,
		OpositorConvocatoriaStage stage,
		@JsonProperty("registration_ref") @Size(max = 120) String registrationRef,
		Map<String, Boolean> checklist,
		@JsonProperty("personal_notes") @Size(max = 4000) String personalNotes) {

	public UserConvocatoriaCreate {
		if (registrationRef != null) {
			registrationRef = registrationRef.strip();
			if (registrationRef.isEmpty()) {
				registrationRef = null;
			}
		}
		if (personalNotes != null) {
			personalNotes = personalNotes.strip();
			if (personalNotes.isEmpty()) {
				personalNotes = null;
			}
		}
	}
}
