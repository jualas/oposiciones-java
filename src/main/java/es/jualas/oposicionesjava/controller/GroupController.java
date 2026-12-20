package es.jualas.oposicionesjava.controller;

import es.jualas.oposicionesjava.dto.AddMember;
import es.jualas.oposicionesjava.dto.GroupCreate;
import es.jualas.oposicionesjava.dto.GroupOut;
import es.jualas.oposicionesjava.dto.GroupUpdate;
import es.jualas.oposicionesjava.dto.MembershipOut;
import es.jualas.oposicionesjava.service.GroupService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/groups")
public class GroupController {

	private final GroupService groups;

	public GroupController(GroupService groups) {
		this.groups = groups;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public GroupOut create(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody GroupCreate body) {
		return groups.create(AuthenticatedUsers.uid(jwt), body);
	}

	@GetMapping
	public List<GroupOut> list(@AuthenticationPrincipal Jwt jwt) {
		return groups.listMine(AuthenticatedUsers.uid(jwt));
	}

	@PatchMapping("/{groupId}")
	public GroupOut update(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer groupId,
			@Valid @RequestBody GroupUpdate body) {
		return groups.update(AuthenticatedUsers.uid(jwt), groupId, body);
	}

	@PostMapping("/{groupId}/members")
	@ResponseStatus(HttpStatus.CREATED)
	public MembershipOut addMember(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer groupId,
			@Valid @RequestBody AddMember body) {
		return groups.addMember(AuthenticatedUsers.uid(jwt), groupId, body);
	}

	@GetMapping("/{groupId}/members")
	public List<MembershipOut> listMembers(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable Integer groupId) {
		return groups.listMembers(AuthenticatedUsers.uid(jwt), groupId);
	}
}
