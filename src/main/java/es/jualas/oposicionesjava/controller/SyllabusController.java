package es.jualas.oposicionesjava.controller;

import es.jualas.oposicionesjava.dto.ScheduleCreated;
import es.jualas.oposicionesjava.dto.SyllabusCreate;
import es.jualas.oposicionesjava.dto.SyllabusItemCreate;
import es.jualas.oposicionesjava.dto.SyllabusItemOut;
import es.jualas.oposicionesjava.dto.SyllabusItemPatch;
import es.jualas.oposicionesjava.dto.SyllabusOut;
import es.jualas.oposicionesjava.dto.SyllabusPatch;
import es.jualas.oposicionesjava.dto.SyllabusScheduleIn;
import es.jualas.oposicionesjava.dto.SyllabusVisibleBlock;
import es.jualas.oposicionesjava.service.SyllabusTrainerService;
import es.jualas.oposicionesjava.service.SyllabusVisibleService;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SyllabusController {

	private final SyllabusVisibleService syllabus;
	private final SyllabusTrainerService trainerSyllabus;

	public SyllabusController(SyllabusVisibleService syllabus, SyllabusTrainerService trainerSyllabus) {
		this.syllabus = syllabus;
		this.trainerSyllabus = trainerSyllabus;
	}

	@GetMapping("/api/groups/{groupId}/syllabus-visible")
	public List<SyllabusVisibleBlock> visible(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer groupId) {
		return syllabus.visible(AuthenticatedUsers.uid(jwt), groupId, AuthenticatedUsers.activeRole(jwt));
	}

	@PostMapping("/api/groups/{groupId}/syllabi")
	@ResponseStatus(HttpStatus.CREATED)
	public SyllabusOut create(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer groupId,
			@Valid @RequestBody SyllabusCreate body) {
		return trainerSyllabus.create(AuthenticatedUsers.uid(jwt), groupId, body);
	}

	@GetMapping("/api/groups/{groupId}/syllabi")
	public List<SyllabusOut> list(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer groupId) {
		return trainerSyllabus.list(AuthenticatedUsers.uid(jwt), groupId);
	}

	@PatchMapping("/api/syllabi/{syllabusId}")
	public SyllabusOut patch(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer syllabusId,
			@Valid @RequestBody SyllabusPatch body) {
		return trainerSyllabus.patch(AuthenticatedUsers.uid(jwt), syllabusId, body);
	}

	@PostMapping("/api/syllabi/{syllabusId}/items")
	@ResponseStatus(HttpStatus.CREATED)
	public SyllabusItemOut createItem(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer syllabusId,
			@Valid @RequestBody SyllabusItemCreate body) {
		return trainerSyllabus.createItem(AuthenticatedUsers.uid(jwt), syllabusId, body);
	}

	@GetMapping("/api/syllabi/{syllabusId}/items")
	public List<SyllabusItemOut> listItems(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer syllabusId) {
		return trainerSyllabus.listItems(AuthenticatedUsers.uid(jwt), syllabusId);
	}

	@PatchMapping("/api/syllabus-items/{itemId}")
	public SyllabusItemOut patchItem(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer itemId,
			@Valid @RequestBody SyllabusItemPatch body) {
		return trainerSyllabus.patchItem(AuthenticatedUsers.uid(jwt), itemId, body);
	}

	@DeleteMapping("/api/syllabus-items/{itemId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteItem(@AuthenticationPrincipal Jwt jwt, @PathVariable Integer itemId) {
		trainerSyllabus.deleteItem(AuthenticatedUsers.uid(jwt), itemId);
	}

	@PostMapping("/api/syllabus-items/{itemId}/schedule")
	@ResponseStatus(HttpStatus.CREATED)
	public ScheduleCreated setSchedule(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer itemId,
			@Valid @RequestBody SyllabusScheduleIn body) {
		return trainerSyllabus.setSchedule(AuthenticatedUsers.uid(jwt), itemId, body);
	}
}
