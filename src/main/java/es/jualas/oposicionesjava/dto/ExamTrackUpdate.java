package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.AdministrationLevel;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record ExamTrackUpdate(
		@Size(min = 1, max = 300) String title,
		@JsonProperty("administration_level") AdministrationLevel administrationLevel,
		@JsonProperty("is_published") Boolean published,
		@JsonProperty("profile_metadata") Map<String, Object> profileMetadata) {
}
