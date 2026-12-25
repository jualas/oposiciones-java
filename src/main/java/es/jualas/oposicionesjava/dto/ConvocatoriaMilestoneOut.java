package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.ConvocatoriaMilestone;
import es.jualas.oposicionesjava.domain.MilestoneKind;
import java.time.LocalDate;

public record ConvocatoriaMilestoneOut(
		Integer id,
		@JsonProperty("convocatoria_id") Integer convocatoriaId,
		MilestoneKind kind,
		String title,
		@JsonProperty("starts_at") LocalDate startsAt,
		@JsonProperty("ends_at") LocalDate endsAt,
		@JsonProperty("is_critical") boolean critical,
		@JsonProperty("official_url") String officialUrl,
		String notes,
		@JsonProperty("sort_order") int sortOrder) {

	public static ConvocatoriaMilestoneOut from(ConvocatoriaMilestone m) {
		return new ConvocatoriaMilestoneOut(
			m.getId(),
			m.getConvocatoria().getId(),
			m.getKind(),
			m.getTitle(),
			m.getStartsAt(),
			m.getEndsAt(),
			m.isCritical(),
			m.getOfficialUrl(),
			m.getNotes(),
			m.getSortOrder());
	}
}
