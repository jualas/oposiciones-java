package es.jualas.oposicionesjava.controller;

import es.jualas.oposicionesjava.dto.ConvocatoriaOut;
import es.jualas.oposicionesjava.dto.UserConvocatoriaCreate;
import es.jualas.oposicionesjava.dto.UserConvocatoriaOut;
import es.jualas.oposicionesjava.dto.UserConvocatoriaUpdate;
import es.jualas.oposicionesjava.service.ConvocatoriaService;
import es.jualas.oposicionesjava.service.UserConvocatoriaService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ConvocatoriaController {

	private final ConvocatoriaService convocatorias;
	private final UserConvocatoriaService userConvocatorias;

	public ConvocatoriaController(
			ConvocatoriaService convocatorias,
			UserConvocatoriaService userConvocatorias) {
		this.convocatorias = convocatorias;
		this.userConvocatorias = userConvocatorias;
	}

	@GetMapping("/convocatorias")
	public List<ConvocatoriaOut> listCatalog(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(name = "track_id", required = false) Integer trackId,
			@RequestParam(name = "include_unpublished", defaultValue = "false") boolean includeUnpublished) {
		return convocatorias.listCatalog(
			AuthenticatedUsers.uid(jwt),
			AuthenticatedUsers.activeRole(jwt),
			trackId,
			includeUnpublished);
	}

	@GetMapping("/convocatorias/{convocatoriaId}")
	public ConvocatoriaOut getDetail(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer convocatoriaId) {
		return convocatorias.getDetail(
			AuthenticatedUsers.uid(jwt),
			AuthenticatedUsers.activeRole(jwt),
			convocatoriaId);
	}

	@GetMapping("/me/convocatorias")
	public List<UserConvocatoriaOut> listMine(@AuthenticationPrincipal Jwt jwt) {
		return userConvocatorias.listMine(
			AuthenticatedUsers.uid(jwt),
			AuthenticatedUsers.activeRole(jwt));
	}

	@PostMapping("/me/convocatorias")
	@ResponseStatus(HttpStatus.CREATED)
	public UserConvocatoriaOut track(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody UserConvocatoriaCreate body) {
		return userConvocatorias.track(
			AuthenticatedUsers.uid(jwt),
			AuthenticatedUsers.activeRole(jwt),
			body);
	}

	@PatchMapping("/me/convocatorias/{trackingId}")
	public UserConvocatoriaOut updateMine(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer trackingId,
			@Valid @RequestBody UserConvocatoriaUpdate body) {
		return userConvocatorias.update(
			AuthenticatedUsers.uid(jwt),
			AuthenticatedUsers.activeRole(jwt),
			trackingId,
			body);
	}

	@DeleteMapping("/me/convocatorias/{trackingId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void untrack(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer trackingId) {
		userConvocatorias.untrack(
			AuthenticatedUsers.uid(jwt),
			AuthenticatedUsers.activeRole(jwt),
			trackingId);
	}
}
