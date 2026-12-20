package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.ExamTrack;
import es.jualas.oposicionesjava.repository.ExamTrackRepository;
import es.jualas.oposicionesjava.repository.TrainerTrackEntitlementRepository;

final class TrackAssignments {

	private TrackAssignments() {
	}

	static ExamTrack requireAssignable(
			ExamTrackRepository tracks,
			TrainerTrackEntitlementRepository entitlements,
			Integer trainerId,
			Integer trackId) {
		ExamTrack track = tracks.findById(trackId).orElse(null);
		if (track == null || !track.isPublished()
				|| !entitlements.existsByTrainer_IdAndTrack_Id(trainerId, trackId)) {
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
