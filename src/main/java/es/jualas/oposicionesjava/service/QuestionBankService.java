package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.ExamTrack;
import es.jualas.oposicionesjava.domain.Group;
import es.jualas.oposicionesjava.domain.Question;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.dto.QuestionCreate;
import es.jualas.oposicionesjava.dto.QuestionOut;
import es.jualas.oposicionesjava.dto.QuestionReviewPatch;
import es.jualas.oposicionesjava.repository.ExamTrackRepository;
import es.jualas.oposicionesjava.repository.GroupRepository;
import es.jualas.oposicionesjava.repository.QuestionRepository;
import es.jualas.oposicionesjava.repository.TrainerTrackEntitlementRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuestionBankService {

	private final UserRepository users;
	private final QuestionRepository questions;
	private final GroupRepository groups;
	private final ExamTrackRepository tracks;
	private final TrainerTrackEntitlementRepository entitlements;

	public QuestionBankService(
			UserRepository users,
			QuestionRepository questions,
			GroupRepository groups,
			ExamTrackRepository tracks,
			TrainerTrackEntitlementRepository entitlements) {
		this.users = users;
		this.questions = questions;
		this.groups = groups;
		this.tracks = tracks;
		this.entitlements = entitlements;
	}

	@Transactional(readOnly = true)
	public List<QuestionOut> list(Integer userId, Boolean pendingReview, Integer trackId) {
		User actor = requireReviewer(userId);
		Set<Integer> allowedTracks = actor.getRole() == UserRole.formador
			? entitlements.findTrackIdsByTrainerId(actor.getId())
			: Set.of();
		return questions.findAllNewestFirst().stream()
			.filter(q -> canAccess(actor, q, allowedTracks))
			.filter(q -> pendingReview == null || Boolean.TRUE.equals(q.getPendingReview()) == pendingReview)
			.filter(q -> trackId == null || (q.getTrack() != null && trackId.equals(q.getTrack().getId())))
			.map(QuestionOut::from)
			.toList();
	}

	@Transactional
	public QuestionOut review(Integer userId, Integer questionId, QuestionReviewPatch body) {
		User actor = requireReviewer(userId);
		Question question = questions.findDetailedById(questionId).orElseThrow(QuestionNotFoundException::new);
		if (actor.getRole() == UserRole.formador) {
			Set<Integer> allowedTracks = entitlements.findTrackIdsByTrainerId(actor.getId());
			if (!canAccess(actor, question, allowedTracks)) {
				throw new QuestionNotFoundException();
			}
		}
		question.markPendingReview(Boolean.TRUE.equals(body.pendingReview()));
		return QuestionOut.from(questions.save(question));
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
		ExamTrack track = body.trackId() == null
			? null
			: TrackAssignments.requireAssignable(tracks, entitlements, trainer.getId(), body.trackId());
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

	private User requireReviewer(Integer userId) {
		User user = ActiveUsers.require(users, userId);
		if (user.getRole() != UserRole.formador && user.getRole() != UserRole.administrador) {
			throw new TrainerForbiddenException();
		}
		return user;
	}

	private static boolean canAccess(User actor, Question question, Set<Integer> allowedTracks) {
		if (actor.getRole() == UserRole.administrador) {
			return true;
		}
		if (question.getGroup() != null) {
			return question.getGroup().getOwner() != null
				&& actor.getId().equals(question.getGroup().getOwner().getId());
		}
		return question.getTrack() != null && allowedTracks.contains(question.getTrack().getId());
	}
}

