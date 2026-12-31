package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.TrackSyllabusItem;

public record TrackSyllabusDiffItemOut(
		String uid,
		String block,
		Integer number,
		String title,
		@JsonProperty("previous_title") String previousTitle,
		@JsonProperty("change_type") String changeType) {

	public static TrackSyllabusDiffItemOut added(TrackSyllabusItem item) {
		return new TrackSyllabusDiffItemOut(
			item.getUid(), item.getBlock(), item.getNumber(), item.getTitle(), null, "added");
	}

	public static TrackSyllabusDiffItemOut removed(TrackSyllabusItem item) {
		return new TrackSyllabusDiffItemOut(
			item.getUid(), item.getBlock(), item.getNumber(), item.getTitle(), item.getTitle(), "removed");
	}

	public static TrackSyllabusDiffItemOut modified(TrackSyllabusItem prev, TrackSyllabusItem current) {
		return new TrackSyllabusDiffItemOut(
			current.getUid(), current.getBlock(), current.getNumber(), current.getTitle(), prev.getTitle(), "modified");
	}
}
