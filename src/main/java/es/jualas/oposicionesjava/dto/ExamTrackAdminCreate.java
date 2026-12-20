package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.AdministrationLevel;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Map;

public record ExamTrackAdminCreate(
		@NotBlank @Size(max = 120) String slug,
		@NotBlank @Size(max = 300) String title,
		@JsonProperty("administration_level") AdministrationLevel administrationLevel,
		@JsonProperty("is_published") Boolean published,
		@JsonProperty("profile_metadata") Map<String, Object> profileMetadata) {

	public ExamTrackAdminCreate {
		if (slug != null) {
			slug = slug.trim();
		}
		if (title != null) {
			title = title.trim();
		}
		if (administrationLevel == null) {
			administrationLevel = AdministrationLevel.estatal;
		}
		if (published == null) {
			published = false;
		}
	}
}
