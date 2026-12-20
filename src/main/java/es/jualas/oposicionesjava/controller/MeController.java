package es.jualas.oposicionesjava.controller;

import es.jualas.oposicionesjava.dto.MemberGroupOut;
import es.jualas.oposicionesjava.service.MemberGroupService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/me")
public class MeController {

	private final MemberGroupService memberGroups;

	public MeController(MemberGroupService memberGroups) {
		this.memberGroups = memberGroups;
	}

	@GetMapping("/member-groups")
	public List<MemberGroupOut> memberGroups(@AuthenticationPrincipal Jwt jwt) {
		return memberGroups.list(AuthenticatedUsers.uid(jwt));
	}
}
