package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.ExamTrack;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.repository.ExamTrackRepository;
import es.jualas.oposicionesjava.repository.TrainerTrackEntitlementRepository;

final class TrackAssignments {

	private TrackAssignments() {
	}

	static ExamTrack requireAssignable(
			ExamTrackRepository tracks,
			TrainerTrackEntitlementRepository entitlements,
			User trainer,
			Integer trackId) {
		ExamTrack track = tracks.findById(trackId).orElse(null);
		if (track == null || !track.isPublished()) {
			throw new TrackNotAssignableException();
		}
		if (trainer.getRole() != UserRole.administrador
				&& !entitlements.existsByTrainer_IdAndTrack_Id(trainer.getId(), trackId)) {
			throw new TrackNotAssignableException();
		}
		return track;
	}

	static ExamTrack optionalTrack(ExamTrackRepository tracks, Integer trackId) {
		if (trackId == null) {
			return null;
		}
		return tracks.findById(trackId).orElseThrow(TrackMissingException::new);
	}
}

