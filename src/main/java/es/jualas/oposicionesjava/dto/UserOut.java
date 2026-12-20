package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.domain.UserRole;
import java.time.LocalDateTime;

public record UserOut(
		Integer id,
		String email,
		UserRole role,
		@JsonProperty("full_name") String fullName,
		@JsonProperty("is_active") boolean active,
		@JsonProperty("convocatoria_id") String convocatoriaId,
		@JsonProperty("convocatoria_set_at") LocalDateTime convocatoriaSetAt) {

	public static UserOut from(User user) {
		return new UserOut(
			user.getId(),
			user.getEmail(),
			user.getRole(),
			user.getFullName(),
			user.isActive(),
			user.getConvocatoriaId(),
			user.getConvocatoriaSetAt());
	}
}
