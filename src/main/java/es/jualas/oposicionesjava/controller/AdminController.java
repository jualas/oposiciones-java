package es.jualas.oposicionesjava.controller;

import es.jualas.oposicionesjava.dto.AdminTrainerStatsGroup;
import es.jualas.oposicionesjava.dto.ContentPackageImportOut;
import es.jualas.oposicionesjava.dto.CuerpoCatalogOut;
import es.jualas.oposicionesjava.dto.CuerpoPrepararOut;
import es.jualas.oposicionesjava.dto.EntitlementCreate;
import es.jualas.oposicionesjava.dto.ExamTrackAdminCreate;
import es.jualas.oposicionesjava.dto.ExamTrackOut;
import es.jualas.oposicionesjava.dto.ExamTrackUpdate;
import es.jualas.oposicionesjava.dto.PackageTopicsIn;
import es.jualas.oposicionesjava.dto.PackageTopicsOut;
import es.jualas.oposicionesjava.dto.TrainerTrackEntitlementAdminOut;
import es.jualas.oposicionesjava.dto.TrainerTrackEntitlementOut;
import es.jualas.oposicionesjava.dto.UserConvocatoriaPatch;
import es.jualas.oposicionesjava.dto.UserOut;
import es.jualas.oposicionesjava.service.AdminService;
import es.jualas.oposicionesjava.service.ContentPackageImporter;
import es.jualas.oposicionesjava.service.CuerpoCatalogService;
import es.jualas.oposicionesjava.service.TrackTopicService;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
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

@Validated
@RestController
@RequestMapping("/api/admin")
public class AdminController {

	private final AdminService admin;
	private final ContentPackageImporter packages;
	private final CuerpoCatalogService cuerpos;
	private final TrackTopicService topics;

	public AdminController(
			AdminService admin,
			ContentPackageImporter packages,
			CuerpoCatalogService cuerpos,
			TrackTopicService topics) {
		this.admin = admin;
		this.packages = packages;
		this.cuerpos = cuerpos;
		this.topics = topics;
	}

	@GetMapping("/cuerpos")
	public CuerpoCatalogOut listCuerpos(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(required = false) @Size(max = 120) String q,
			@RequestParam(required = false) @Size(max = 40) String familia,
			@RequestParam(required = false) @Size(max = 8) String grupo) {
		return cuerpos.list(AuthenticatedUsers.uid(jwt), q, familia, grupo);
	}

	@PostMapping("/cuerpos/{cuerpoId}/preparar")
	public CuerpoPrepararOut prepararCuerpo(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable String cuerpoId) {
		return cuerpos.preparar(AuthenticatedUsers.uid(jwt), cuerpoId);
	}

	@PostMapping("/content-packages")
	public ResponseEntity<ContentPackageImportOut> importPackage(
			@AuthenticationPrincipal Jwt jwt,
			@RequestBody byte[] body) {
		ContentPackageImportOut result = packages.importPackage(AuthenticatedUsers.uid(jwt), body);
		HttpStatus status = result.alreadyImported() ? HttpStatus.OK : HttpStatus.CREATED;
		return ResponseEntity.status(status).body(result);
	}

	@PostMapping("/content-packages/{package_id}/topics")
	public PackageTopicsOut assignTopics(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable("package_id") String packageId,
			@Valid @RequestBody PackageTopicsIn body) {
		return topics.assign(AuthenticatedUsers.uid(jwt), packageId, body.topics());
	}

	@GetMapping("/entitlements")
	public List<TrainerTrackEntitlementAdminOut> listEntitlements(@AuthenticationPrincipal Jwt jwt) {
		return admin.listEntitlements(AuthenticatedUsers.uid(jwt));
	}

	@PostMapping("/entitlements")
	@ResponseStatus(HttpStatus.CREATED)
	public TrainerTrackEntitlementOut grant(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody EntitlementCreate body) {
		return admin.grant(AuthenticatedUsers.uid(jwt), body);
	}

	@DeleteMapping("/entitlements")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void revoke(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam("trainer_id") @NotNull Integer trainerId,
			@RequestParam("track_id") @NotNull Integer trackId) {
		admin.revoke(AuthenticatedUsers.uid(jwt), trainerId, trackId);
	}

	@PostMapping("/exam-tracks")
	@ResponseStatus(HttpStatus.CREATED)
	public ExamTrackOut createTrack(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody ExamTrackAdminCreate body) {
		return admin.createTrack(AuthenticatedUsers.uid(jwt), body);
	}

	@PatchMapping("/exam-tracks/{trackId}")
	public ExamTrackOut patchTrack(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer trackId,
			@Valid @RequestBody ExamTrackUpdate body) {
		return admin.patchTrack(AuthenticatedUsers.uid(jwt), trackId, body);
	}

	@GetMapping("/trainer-stats")
	public List<AdminTrainerStatsGroup> trainerStats(@AuthenticationPrincipal Jwt jwt) {
		return admin.trainerStats(AuthenticatedUsers.uid(jwt));
	}

	@PatchMapping("/users/{userId}/convocatoria")
	public UserOut setConvocatoria(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer userId,
			@Valid @RequestBody UserConvocatoriaPatch body) {
		return admin.setConvocatoria(AuthenticatedUsers.uid(jwt), userId, body);
	}
}
