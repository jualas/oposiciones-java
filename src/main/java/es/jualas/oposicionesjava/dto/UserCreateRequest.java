package es.jualas.oposicionesjava.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import es.jualas.oposicionesjava.domain.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UserCreateRequest(
		@NotBlank @Email @Size(max = 320) String email,
		@NotBlank @Size(min = 8, max = 128) String password,
		@JsonProperty("full_name") @Size(max = 200) String fullName,
		UserRole role,
		@JsonProperty("convocatoria_id") @Size(max = 160) String convocatoriaId) {

	public UserCreateRequest {
		if (role == null) {
			role = UserRole.opositor;
		}
		if (email != null) {
			email = email.trim();
		}
		if (convocatoriaId != null) {
			convocatoriaId = convocatoriaId.strip();
			if (convocatoriaId.isEmpty()) {
				convocatoriaId = null;
			}
		}
	}
}
