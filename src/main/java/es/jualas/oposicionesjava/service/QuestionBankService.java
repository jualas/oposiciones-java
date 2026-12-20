package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.ExamTrack;
import es.jualas.oposicionesjava.domain.Group;
import es.jualas.oposicionesjava.domain.Question;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.dto.QuestionCreate;
import es.jualas.oposicionesjava.dto.QuestionOut;
import es.jualas.oposicionesjava.repository.ExamTrackRepository;
import es.jualas.oposicionesjava.repository.GroupRepository;
import es.jualas.oposicionesjava.repository.QuestionRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuestionBankService {

	private final UserRepository users;
	private final QuestionRepository questions;
	private final GroupRepository groups;
	private final ExamTrackRepository tracks;

	public QuestionBankService(
			UserRepository users,
			QuestionRepository questions,
			GroupRepository groups,
			ExamTrackRepository tracks) {
		this.users = users;
		this.questions = questions;
		this.groups = groups;
		this.tracks = tracks;
	}

	@Transactional(readOnly = true)
	public List<QuestionOut> list(Integer userId) {
		TrainerAccess.requireFormador(users, userId);
		return questions.findAllNewestFirst().stream().map(QuestionOut::from).toList();
	}

	@Transactional
	public QuestionOut create(Integer userId, QuestionCreate body) {
		User trainer = TrainerAccess.requireFormador(users, userId);
		if (body.correctIndex() >= body.options().size()) {
			throw new CorrectIndexOutOfRangeException();
		}
		Group group = null;
		if (body.groupId() != null) {
			group = groups.findDetailedById(body.groupId()).orElseThrow(GroupNotFoundException::new);
			if (!trainer.getId().equals(group.getOwner().getId())) {
				throw new GroupNotFoundException();
			}
		}
		ExamTrack track = TrackAssignments.optionalTrack(tracks, body.trackId());
		Question saved = questions.save(Question.create(
			body.text(),
			body.options(),
			body.correctIndex(),
			body.articleRef(),
			body.source(),
			Boolean.TRUE.equals(body.pendingReview()),
			group,
			track));
		return QuestionOut.from(saved);
	}
}
