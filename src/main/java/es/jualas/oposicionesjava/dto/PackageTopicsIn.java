package es.jualas.oposicionesjava.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.Map;

/** Tema de cada pregunta de un paquete ya cargado: identificador externo → uid del temario. */
public record PackageTopicsIn(
		@NotEmpty @Size(max = 5000) Map<@NotBlank @Size(max = 120) String, @NotBlank @Size(max = 80) String> topics) {
}
