package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

public record TrainerStatsGroup(
		@JsonProperty("group_id") Integer groupId,
		@JsonProperty("group_name") String groupName,
		List<TrainerStatsUser> members,
		@JsonProperty("weak_articles") List<List<Object>> weakArticles) {
}
