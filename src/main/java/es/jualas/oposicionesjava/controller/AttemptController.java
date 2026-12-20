package es.jualas.oposicionesjava.controller;

import es.jualas.oposicionesjava.dto.AttemptCreate;
import es.jualas.oposicionesjava.dto.AttemptOut;
import es.jualas.oposicionesjava.service.AttemptService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/attempts")
public class AttemptController {

	private final AttemptService attempts;

	public AttemptController(AttemptService attempts) {
		this.attempts = attempts;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public AttemptOut submit(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody AttemptCreate body) {
		return attempts.submit(AuthenticatedUsers.uid(jwt), body);
	}

	@GetMapping("/mine")
	public List<AttemptOut> mine(@AuthenticationPrincipal Jwt jwt) {
		return attempts.mine(AuthenticatedUsers.uid(jwt));
	}
}
