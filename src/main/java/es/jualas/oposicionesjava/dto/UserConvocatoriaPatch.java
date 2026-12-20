package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Size;

public record UserConvocatoriaPatch(
		@JsonProperty("convocatoria_id") @Size(max = 160) String convocatoriaId) {

	public UserConvocatoriaPatch {
		if (convocatoriaId != null) {
			convocatoriaId = convocatoriaId.strip();
			if (convocatoriaId.isEmpty()) {
				convocatoriaId = null;
			}
		}
	}
}
