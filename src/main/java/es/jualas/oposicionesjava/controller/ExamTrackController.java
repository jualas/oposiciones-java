package es.jualas.oposicionesjava.controller;

import es.jualas.oposicionesjava.dto.ExamTrackOut;
import es.jualas.oposicionesjava.service.ExamTrackService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ExamTrackController {

	private final ExamTrackService tracks;

	public ExamTrackController(ExamTrackService tracks) {
		this.tracks = tracks;
	}

	@GetMapping("/api/exam-tracks")
	public List<ExamTrackOut> list(@AuthenticationPrincipal Jwt jwt) {
		return tracks.list(AuthenticatedUsers.uid(jwt), AuthenticatedUsers.activeRole(jwt));
	}
}
