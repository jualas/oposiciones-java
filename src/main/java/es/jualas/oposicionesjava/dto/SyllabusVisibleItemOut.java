package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.SyllabusItem;
import java.time.LocalDateTime;

public record SyllabusVisibleItemOut(
		Integer id,
		String title,
		String body,
		@JsonProperty("opens_at") LocalDateTime opensAt) {

	public static SyllabusVisibleItemOut from(SyllabusItem item, LocalDateTime opensAt) {
		return new SyllabusVisibleItemOut(item.getId(), item.getTitle(), item.getBody(), opensAt);
	}
}
