package es.jualas.oposicionesjava.dto;

import es.jualas.oposicionesjava.domain.UserRole;
import jakarta.validation.constraints.NotNull;

public record RoleSwitchRequest(@NotNull UserRole role) {
}
