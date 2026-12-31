package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.OpositorConvocatoriaStage;

public record TrainerStatsUser(
		@JsonProperty("user_id") Integer userId,
		String email,
		@JsonProperty("attempts_total") long attemptsTotal,
		@JsonProperty("attempts_correct") long attemptsCorrect,
		double accuracy,
		@JsonProperty("convocatoria_id") String convocatoriaId,
		@JsonProperty("convocatoria_stage") OpositorConvocatoriaStage convocatoriaStage,
		@JsonProperty("convocatoria_title") String convocatoriaTitle) {
}
