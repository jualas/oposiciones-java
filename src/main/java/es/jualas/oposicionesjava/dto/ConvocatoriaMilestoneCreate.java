package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.MilestoneKind;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record ConvocatoriaMilestoneCreate(
		@NotNull MilestoneKind kind,
		@NotBlank @Size(max = 200) String title,
		@JsonProperty("starts_at") LocalDate startsAt,
		@JsonProperty("ends_at") LocalDate endsAt,
		@JsonProperty("is_critical") Boolean critical,
		@JsonProperty("official_url") @Size(max = 500) String officialUrl,
		@Size(max = 500) String notes,
		@JsonProperty("sort_order") Integer sortOrder) {

	public ConvocatoriaMilestoneCreate {
		if (title != null) {
			title = title.strip();
		}
		if (officialUrl != null) {
			officialUrl = officialUrl.strip();
			if (officialUrl.isEmpty()) {
				officialUrl = null;
			}
		}
		if (notes != null) {
			notes = notes.strip();
			if (notes.isEmpty()) {
				notes = null;
			}
		}
		if (critical == null) {
			critical = false;
		}
		if (sortOrder == null) {
			sortOrder = 0;
		}
	}
}
