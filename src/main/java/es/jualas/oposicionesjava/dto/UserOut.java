package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.domain.UserRole;
import java.time.LocalDateTime;
import java.util.List;

public record UserOut(
		Integer id,
		String email,
		UserRole role,
		@JsonProperty("base_role") UserRole baseRole,
		@JsonProperty("available_roles") List<UserRole> availableRoles,
		@JsonProperty("full_name") String fullName,
		@JsonProperty("is_active") boolean active,
		@JsonProperty("convocatoria_id") String convocatoriaId,
		@JsonProperty("convocatoria_set_at") LocalDateTime convocatoriaSetAt) {

	private static final List<UserRole> ADMIN_AVAILABLE_ROLES =
		List.of(UserRole.administrador, UserRole.formador, UserRole.opositor);

	public static UserOut from(User user) {
		return from(user, user.getRole());
	}

	public static UserOut from(User user, UserRole activeRole) {
		UserRole base = user.getRole();
		UserRole effective = (base == UserRole.administrador && activeRole != null) ? activeRole : base;
		List<UserRole> available = base == UserRole.administrador ? ADMIN_AVAILABLE_ROLES : List.of(base);
		return new UserOut(
			user.getId(),
			user.getEmail(),
			effective,
			base,
			available,
			user.getFullName(),
			user.isActive(),
			user.getConvocatoriaId(),
			user.getConvocatoriaSetAt());
	}
}

