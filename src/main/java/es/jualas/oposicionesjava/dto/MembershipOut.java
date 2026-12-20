package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.Membership;
import es.jualas.oposicionesjava.domain.User;
import java.time.LocalDateTime;

public record MembershipOut(
		Integer id,
		@JsonProperty("user_id") Integer userId,
		@JsonProperty("group_id") Integer groupId,
		@JsonProperty("joined_at") LocalDateTime joinedAt,
		@JsonProperty("user_email") String userEmail) {

	public static MembershipOut from(Membership membership) {
		User user = membership.getUser();
		return new MembershipOut(
			membership.getId(),
			user == null ? null : user.getId(),
			membership.getGroup() == null ? null : membership.getGroup().getId(),
			membership.getJoinedAt(),
			user == null ? null : user.getEmail());
	}
}
