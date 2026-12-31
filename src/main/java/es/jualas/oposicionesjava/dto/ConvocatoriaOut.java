package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.Convocatoria;
import es.jualas.oposicionesjava.domain.ConvocatoriaMilestone;
import es.jualas.oposicionesjava.domain.ConvocatoriaPhase;
import es.jualas.oposicionesjava.domain.ConvocatoriaTurn;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record ConvocatoriaOut(
		Integer id,
		@JsonProperty("track_id") Integer trackId,
		@JsonProperty("track_slug") String trackSlug,
		@JsonProperty("track_title") String trackTitle,
		String code,
		String title,
		Integer year,
		ConvocatoriaTurn turn,
		Integer seats,
		@JsonProperty("boe_id") String boeId,
		@JsonProperty("boe_url") String boeUrl,
		@JsonProperty("portal_url") String portalUrl,
		ConvocatoriaPhase phase,
		@JsonProperty("is_published") boolean published,
		List<ConvocatoriaMilestoneOut> milestones,
		@JsonProperty("next_critical_milestone") ConvocatoriaMilestoneOut nextCriticalMilestone,
		@JsonProperty("created_at") LocalDateTime createdAt,
		@JsonProperty("updated_at") LocalDateTime updatedAt) {

	public static ConvocatoriaOut from(Convocatoria c, List<ConvocatoriaMilestone> milestones, LocalDate today) {
		List<ConvocatoriaMilestoneOut> milestoneOuts = milestones.stream()
			.map(ConvocatoriaMilestoneOut::from)
			.toList();
		ConvocatoriaMilestoneOut nextCritical = findNextCritical(milestones, today);
		return new ConvocatoriaOut(
			c.getId(),
			c.getTrack().getId(),
			c.getTrack().getSlug(),
			c.getTrack().getTitle(),
			c.getCode(),
			c.getTitle(),
			c.getYear(),
			c.getTurn(),
			c.getSeats(),
			c.getBoeId(),
			c.getBoeUrl(),
			c.getPortalUrl(),
			c.getPhase(),
			c.isPublished(),
			milestoneOuts,
			nextCritical,
			c.getCreatedAt(),
			c.getUpdatedAt());
	}

	private static ConvocatoriaMilestoneOut findNextCritical(List<ConvocatoriaMilestone> milestones, LocalDate today) {
		ConvocatoriaMilestone best = null;
		LocalDate bestDate = null;
		for (ConvocatoriaMilestone m : milestones) {
			if (!m.isCritical()) {
				continue;
			}
			LocalDate deadline = m.effectiveDeadline();
			if (deadline == null || deadline.isBefore(today)) {
				continue;
			}
			if (bestDate == null || deadline.isBefore(bestDate)) {
				best = m;
				bestDate = deadline;
			}
		}
		return best == null ? null : ConvocatoriaMilestoneOut.from(best);
	}
}
