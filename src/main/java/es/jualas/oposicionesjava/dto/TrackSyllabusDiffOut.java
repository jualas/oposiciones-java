package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record TrackSyllabusDiffOut(
		@JsonProperty("track_id") Integer trackId,
		@JsonProperty("from_version") String fromVersion,
		@JsonProperty("to_version") String toVersion,
		@JsonProperty("has_changes") boolean hasChanges,
		List<TrackSyllabusDiffItemOut> added,
		List<TrackSyllabusDiffItemOut> removed,
		List<TrackSyllabusDiffItemOut> modified) {

	public static TrackSyllabusDiffOut empty(Integer trackId, String currentVersion) {
		return new TrackSyllabusDiffOut(trackId, null, currentVersion, false, List.of(), List.of(), List.of());
	}
}
