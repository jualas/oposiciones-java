package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.ConvocatoriaPhase;
import es.jualas.oposicionesjava.domain.ConvocatoriaTurn;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ConvocatoriaCreate(
		@JsonProperty("track_id") @NotNull Integer trackId,
		@NotBlank @Size(max = 120) String code,
		@NotBlank @Size(max = 300) String title,
		@NotNull @Min(2000) @Max(2100) Integer year,
		ConvocatoriaTurn turn,
		@Min(0) Integer seats,
		@JsonProperty("boe_id") @Size(max = 64) String boeId,
		@JsonProperty("boe_url") @Size(max = 500) String boeUrl,
		@JsonProperty("portal_url") @Size(max = 500) String portalUrl,
		ConvocatoriaPhase phase,
		@JsonProperty("is_published") Boolean published) {

	public ConvocatoriaCreate {
		if (code != null) {
			code = code.strip();
		}
		if (title != null) {
			title = title.strip();
		}
		boeId = normalizeNullable(boeId);
		boeUrl = normalizeNullable(boeUrl);
		portalUrl = normalizeNullable(portalUrl);
		if (turn == null) {
			turn = ConvocatoriaTurn.libre;
		}
		if (phase == null) {
			phase = ConvocatoriaPhase.anunciada;
		}
		if (published == null) {
			published = true;
		}
	}

	private static String normalizeNullable(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.strip();
		return trimmed.isEmpty() ? null : trimmed;
	}
}
