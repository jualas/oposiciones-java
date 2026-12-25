package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.OpositorConvocatoriaStage;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record UserConvocatoriaUpdate(
		@JsonProperty("is_primary") Boolean primary,
		OpositorConvocatoriaStage stage,
		@JsonProperty("registration_ref") @Size(max = 120) String registrationRef,
		Map<String, Boolean> checklist,
		@JsonProperty("personal_notes") @Size(max = 4000) String personalNotes) {

	public UserConvocatoriaUpdate {
		if (registrationRef != null) {
			registrationRef = registrationRef.strip();
		}
		if (personalNotes != null) {
			personalNotes = personalNotes.strip();
		}
	}
}
