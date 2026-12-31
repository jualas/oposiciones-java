package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.MilestoneKind;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record ConvocatoriaMilestoneUpdate(
		MilestoneKind kind,
		@Size(min = 1, max = 200) String title,
		@JsonProperty("starts_at") LocalDate startsAt,
		@JsonProperty("ends_at") LocalDate endsAt,
		@JsonProperty("is_critical") Boolean critical,
		@JsonProperty("official_url") @Size(max = 500) String officialUrl,
		@Size(max = 500) String notes,
		@JsonProperty("sort_order") Integer sortOrder) {

	public ConvocatoriaMilestoneUpdate {
		if (title != null) {
			title = title.strip();
		}
		if (officialUrl != null) {
			officialUrl = officialUrl.strip();
		}
		if (notes != null) {
			notes = notes.strip();
		}
	}
}
