package es.jualas.oposicionesjava.controller;

import es.jualas.oposicionesjava.dto.McpConnectionConfigOut;
import es.jualas.oposicionesjava.dto.RefreshTokenRequest;
import es.jualas.oposicionesjava.dto.RoleSwitchRequest;
import es.jualas.oposicionesjava.dto.TokenResponse;
import es.jualas.oposicionesjava.dto.UserConvocatoriaEventOut;
import es.jualas.oposicionesjava.dto.UserConvocatoriaPatch;
import es.jualas.oposicionesjava.dto.UserCreateRequest;
import es.jualas.oposicionesjava.dto.UserOut;
import es.jualas.oposicionesjava.service.ApiTokenManagementForbiddenException;
import es.jualas.oposicionesjava.service.AuthService;
import es.jualas.oposicionesjava.service.UserNotValidException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/register")
	@ResponseStatus(HttpStatus.CREATED)
	public UserOut register(@Valid @RequestBody UserCreateRequest body) {
		return authService.register(body);
	}

	@PostMapping("/login")
	public TokenResponse login(@Valid @RequestBody UserCreateRequest body, HttpServletRequest request) {
		return authService.login(body, clientKey(request));
	}

	@PostMapping("/refresh")
	public TokenResponse refresh(@Valid @RequestBody RefreshTokenRequest body, HttpServletRequest request) {
		return authService.refresh(body, clientKey(request));
	}

	@PostMapping("/logout")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void logout(@Valid @RequestBody RefreshTokenRequest body) {
		authService.logout(body);
	}

	@PostMapping("/switch-role")
	public TokenResponse switchRole(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody RoleSwitchRequest body) {
		if (AuthenticatedUsers.isApiToken(jwt)) {
			throw new ApiTokenManagementForbiddenException("Los tokens de API no pueden cambiar de perfil");
		}
		return authService.switchRole(uid(jwt), body.role());
	}

	@GetMapping("/me")
	public UserOut me(@AuthenticationPrincipal Jwt jwt) {
		return authService.me(uid(jwt), AuthenticatedUsers.activeRole(jwt));
	}

	@GetMapping("/mcp-config")
	public McpConnectionConfigOut mcpConfig(@AuthenticationPrincipal Jwt jwt) {
		return authService.mcpConfig(uid(jwt));
	}

	@PatchMapping("/me/convocatoria")
	public UserOut patchConvocatoria(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody UserConvocatoriaPatch body) {
		return authService.patchConvocatoria(uid(jwt), body, AuthenticatedUsers.activeRole(jwt));
	}

	@GetMapping("/me/convocatoria-history")
	public List<UserConvocatoriaEventOut> convocatoriaHistory(@AuthenticationPrincipal Jwt jwt) {
		return authService.convocatoriaHistory(uid(jwt), AuthenticatedUsers.activeRole(jwt));
	}

	private static String clientKey(HttpServletRequest request) {
		return request.getRemoteAddr();
	}

	private static Integer uid(Jwt jwt) {
		Object uid = jwt.getClaim("uid");
		if (uid instanceof Number number) {
			return number.intValue();
		}
		throw new UserNotValidException();
	}
}
