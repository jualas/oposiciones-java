package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ContentPackageImportOut(
		@JsonProperty("package_id") String packageId,
		@JsonProperty("track_id") Integer trackId,
		@JsonProperty("already_imported") boolean alreadyImported,
		@JsonProperty("questions_created") int questionsCreated,
		@JsonProperty("syllabus_items") int syllabusItems) {
}
