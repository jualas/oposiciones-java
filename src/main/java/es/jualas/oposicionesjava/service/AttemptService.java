package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.Attempt;
import es.jualas.oposicionesjava.domain.Question;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.dto.AttemptCreate;
import es.jualas.oposicionesjava.dto.AttemptOut;
import es.jualas.oposicionesjava.dto.TutorMistakeOut;
import es.jualas.oposicionesjava.repository.AttemptRepository;
import es.jualas.oposicionesjava.repository.QuestionRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttemptService {

	private final UserRepository users;
	private final QuestionRepository questions;
	private final AttemptRepository attempts;

	public AttemptService(UserRepository users, QuestionRepository questions, AttemptRepository attempts) {
		this.users = users;
		this.questions = questions;
		this.attempts = attempts;
	}

	@Transactional
	public AttemptOut submit(Integer userId, AttemptCreate body) {
		User user = ActiveUsers.require(users, userId);
		Question question = questions.findById(body.questionId()).orElseThrow(QuestionNotFoundException::new);
		if (Boolean.TRUE.equals(question.getPendingReview())) {
			throw new QuestionNotFoundException();
		}
		int selected = body.selectedIndex();
		int optionCount = question.getOptions() == null ? 0 : question.getOptions().size();
		if (selected < 0 || selected >= optionCount) {
			throw new InvalidAttemptIndexException();
		}
		Attempt saved = attempts.save(Attempt.record(user, question, selected, user.getConvocatoriaId()));
		return AttemptOut.from(saved);
	}

	@Transactional(readOnly = true)
	public List<AttemptOut> mine(Integer userId) {
		ActiveUsers.require(users, userId);
		return attempts.findMine(userId).stream().map(AttemptOut::from).toList();
	}

	@Transactional(readOnly = true)
	public List<TutorMistakeOut> mistakesForTutor(Integer userId) {
		ActiveUsers.require(users, userId);
		return attempts.findMine(userId).stream()
			.filter(attempt -> !attempt.isCorrect())
			.map(attempt -> new TutorMistakeOut(
				attempt.getQuestion().getId(),
				attempt.getQuestion().getText(),
				attempt.getSelectedIndex(),
				attempt.getCreatedAt()))
			.toList();
	}
}
