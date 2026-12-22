package es.jualas.oposicionesjava.controller;

import es.jualas.oposicionesjava.dto.ApiTokenCreateRequest;
import es.jualas.oposicionesjava.dto.ApiTokenCreatedOut;
import es.jualas.oposicionesjava.dto.ApiTokenOut;
import es.jualas.oposicionesjava.service.ApiTokenManagementForbiddenException;
import es.jualas.oposicionesjava.service.ApiTokenService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth/api-tokens")
public class ApiTokenController {

	private final ApiTokenService apiTokens;

	public ApiTokenController(ApiTokenService apiTokens) {
		this.apiTokens = apiTokens;
	}

	@GetMapping
	public List<ApiTokenOut> list(@AuthenticationPrincipal Jwt jwt) {
		requireInteractiveSession(jwt);
		return apiTokens.listMine(AuthenticatedUsers.uid(jwt));
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ApiTokenCreatedOut create(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody ApiTokenCreateRequest body) {
		requireInteractiveSession(jwt);
		return apiTokens.create(AuthenticatedUsers.uid(jwt), body);
	}

	@DeleteMapping("/{token_id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void revoke(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable("token_id") Integer tokenId) {
		requireInteractiveSession(jwt);
		apiTokens.revoke(AuthenticatedUsers.uid(jwt), tokenId);
	}

	private static void requireInteractiveSession(Jwt jwt) {
		if ("api_token".equals(jwt.getClaimAsString("auth_method"))) {
			throw new ApiTokenManagementForbiddenException(
				"Los tokens de API no pueden gestionar otros tokens de API");
		}
	}
}
