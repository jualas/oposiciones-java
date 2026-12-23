package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.Question;
import es.jualas.oposicionesjava.dto.QuestionTake;
import es.jualas.oposicionesjava.repository.QuestionRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PracticeService {

	private final UserRepository users;
	private final QuestionRepository questions;

	public PracticeService(UserRepository users, QuestionRepository questions) {
		this.users = users;
		this.questions = questions;
	}

	@Transactional(readOnly = true)
	public List<QuestionTake> practiceSet(Integer userId, int limit, Integer trackId) {
		return practiceSet(userId, limit, trackId, null);
	}

	@Transactional(readOnly = true)
	public List<QuestionTake> practiceSet(Integer userId, int limit, Integer trackId, String syllabusUid) {
		ActiveUsers.require(users, userId);
		if (trackId == null && syllabusUid != null) {
			throw new TrackRequiredException();
		}
		List<Question> rows;
		if (trackId == null) {
			rows = questions.findByPendingReviewFalse();
		}
		else if (syllabusUid == null) {
			rows = questions.findByPendingReviewFalseAndTrack_Id(trackId);
		}
		else {
			rows = questions.findByPendingReviewFalseAndTrack_IdAndSyllabusUid(trackId, syllabusUid);
		}
		if (trackId == null && mixesTracks(rows)) {
			throw new TrackRequiredException();
		}
		List<Question> chosen;
		if (rows.size() <= limit) {
			chosen = rows;
		}
		else {
			List<Question> copy = new ArrayList<>(rows);
			Collections.shuffle(copy);
			chosen = copy.subList(0, limit);
		}
		return chosen.stream().map(QuestionTake::from).toList();
	}

	private static boolean mixesTracks(List<Question> rows) {
		return rows.stream()
			.filter(question -> question.getTrack() != null)
			.map(question -> question.getTrack().getId())
			.distinct()
			.limit(2)
			.count() > 1;
	}
}
