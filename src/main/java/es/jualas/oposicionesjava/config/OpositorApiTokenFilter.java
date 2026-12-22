package es.jualas.oposicionesjava.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

public class OpositorApiTokenFilter extends OncePerRequestFilter {

	private final RestAuthHandlers authHandlers;

	public OpositorApiTokenFilter(RestAuthHandlers authHandlers) {
		this.authHandlers = authHandlers;
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication instanceof JwtAuthenticationToken jwtAuth) {
			Jwt jwt = jwtAuth.getToken();
			boolean opositorToken = "api_token".equals(jwt.getClaimAsString("auth_method"))
				&& "opositor".equals(jwt.getClaimAsString("role"));
			if (opositorToken && !"/mcp/opositor".equals(request.getRequestURI())) {
				authHandlers.handle(request, response, new AccessDeniedException("Acceso denegado"));
				return;
			}
		}
		filterChain.doFilter(request, response);
	}
}
