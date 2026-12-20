package es.jualas.oposicionesjava.controller;

import es.jualas.oposicionesjava.dto.TrainerStatsGroup;
import es.jualas.oposicionesjava.service.DashboardService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

	private final DashboardService dashboard;

	public DashboardController(DashboardService dashboard) {
		this.dashboard = dashboard;
	}

	@GetMapping("/trainer-summary")
	public List<TrainerStatsGroup> trainerSummary(@AuthenticationPrincipal Jwt jwt) {
		return dashboard.trainerSummary(AuthenticatedUsers.uid(jwt));
	}
}
