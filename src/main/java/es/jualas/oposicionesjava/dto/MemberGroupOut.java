package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.Group;

public record MemberGroupOut(
		@JsonProperty("group_id") Integer groupId,
		String name,
		@JsonProperty("track_id") Integer trackId) {

	public static MemberGroupOut from(Group group) {
		return new MemberGroupOut(
			group.getId(),
			group.getName(),
			group.getTrack() == null ? null : group.getTrack().getId());
	}
}
