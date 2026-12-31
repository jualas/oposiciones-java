package es.jualas.oposicionesjava.controller;

import es.jualas.oposicionesjava.dto.ConvocatoriaCreate;
import es.jualas.oposicionesjava.dto.ConvocatoriaMilestoneCreate;
import es.jualas.oposicionesjava.dto.ConvocatoriaMilestoneOut;
import es.jualas.oposicionesjava.dto.ConvocatoriaMilestoneUpdate;
import es.jualas.oposicionesjava.dto.ConvocatoriaOut;
import es.jualas.oposicionesjava.dto.ConvocatoriaUpdate;
import es.jualas.oposicionesjava.service.ConvocatoriaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/convocatorias")
public class AdminConvocatoriaController {

	private final ConvocatoriaService convocatorias;

	public AdminConvocatoriaController(ConvocatoriaService convocatorias) {
		this.convocatorias = convocatorias;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ConvocatoriaOut create(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody ConvocatoriaCreate body) {
		return convocatorias.create(AuthenticatedUsers.uid(jwt), body);
	}

	@PatchMapping("/{convocatoriaId}")
	public ConvocatoriaOut update(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer convocatoriaId,
			@Valid @RequestBody ConvocatoriaUpdate body) {
		return convocatorias.update(AuthenticatedUsers.uid(jwt), convocatoriaId, body);
	}

	@DeleteMapping("/{convocatoriaId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer convocatoriaId) {
		convocatorias.delete(AuthenticatedUsers.uid(jwt), convocatoriaId);
	}

	@PostMapping("/{convocatoriaId}/milestones")
	@ResponseStatus(HttpStatus.CREATED)
	public ConvocatoriaMilestoneOut addMilestone(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer convocatoriaId,
			@Valid @RequestBody ConvocatoriaMilestoneCreate body) {
		return convocatorias.addMilestone(AuthenticatedUsers.uid(jwt), convocatoriaId, body);
	}

	@PatchMapping("/{convocatoriaId}/milestones/{milestoneId}")
	public ConvocatoriaMilestoneOut updateMilestone(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer convocatoriaId,
			@PathVariable Integer milestoneId,
			@Valid @RequestBody ConvocatoriaMilestoneUpdate body) {
		return convocatorias.updateMilestone(AuthenticatedUsers.uid(jwt), convocatoriaId, milestoneId, body);
	}

	@DeleteMapping("/{convocatoriaId}/milestones/{milestoneId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteMilestone(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer convocatoriaId,
			@PathVariable Integer milestoneId) {
		convocatorias.deleteMilestone(AuthenticatedUsers.uid(jwt), convocatoriaId, milestoneId);
	}
}
