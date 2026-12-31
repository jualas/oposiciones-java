package es.jualas.oposicionesjava.controller;

import es.jualas.oposicionesjava.dto.ExamTrackOut;
import es.jualas.oposicionesjava.dto.TrackSyllabusDiffOut;
import es.jualas.oposicionesjava.dto.TrackTopicOut;
import es.jualas.oposicionesjava.service.ExamTrackService;
import es.jualas.oposicionesjava.service.TrackTopicService;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ExamTrackController {

	private final ExamTrackService tracks;
	private final TrackTopicService topics;

	public ExamTrackController(ExamTrackService tracks, TrackTopicService topics) {
		this.tracks = tracks;
		this.topics = topics;
	}

	@GetMapping("/api/exam-tracks")
	public List<ExamTrackOut> list(@AuthenticationPrincipal Jwt jwt) {
		return tracks.list(AuthenticatedUsers.uid(jwt), AuthenticatedUsers.activeRole(jwt));
	}

	@GetMapping("/api/exam-tracks/{track_id}/topics")
	public List<TrackTopicOut> topics(@AuthenticationPrincipal Jwt jwt, @PathVariable("track_id") Integer trackId) {
		return topics.list(AuthenticatedUsers.uid(jwt), AuthenticatedUsers.activeRole(jwt), trackId);
	}

	@GetMapping("/api/exam-tracks/{track_id}/syllabus-diff")
	public TrackSyllabusDiffOut syllabusDiff(
			@AuthenticationPrincipal Jwt jwt,
			@PathVariable("track_id") Integer trackId) {
		return topics.diffLatestVersions(AuthenticatedUsers.uid(jwt), AuthenticatedUsers.activeRole(jwt), trackId);
	}
}
