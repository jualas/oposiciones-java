package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.ConvocatoriaPhase;
import es.jualas.oposicionesjava.domain.ConvocatoriaTurn;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

public record ConvocatoriaUpdate(
		@Size(min = 1, max = 300) String title,
		@Min(2000) @Max(2100) Integer year,
		ConvocatoriaTurn turn,
		@Min(0) Integer seats,
		@JsonProperty("boe_id") @Size(max = 64) String boeId,
		@JsonProperty("boe_url") @Size(max = 500) String boeUrl,
		@JsonProperty("portal_url") @Size(max = 500) String portalUrl,
		ConvocatoriaPhase phase,
		@JsonProperty("is_published") Boolean published) {

	public ConvocatoriaUpdate {
		if (title != null) {
			title = title.strip();
		}
		if (boeId != null) {
			boeId = boeId.strip();
		}
		if (boeUrl != null) {
			boeUrl = boeUrl.strip();
		}
		if (portalUrl != null) {
			portalUrl = portalUrl.strip();
		}
	}
}
