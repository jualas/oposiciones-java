package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.ExamTrack;
import es.jualas.oposicionesjava.domain.Group;
import es.jualas.oposicionesjava.domain.Question;
import es.jualas.oposicionesjava.domain.QuestionSource;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.dto.QuestionCreate;
import es.jualas.oposicionesjava.dto.QuestionOut;
import es.jualas.oposicionesjava.dto.QuestionPageOut;
import es.jualas.oposicionesjava.dto.QuestionReviewPatch;
import es.jualas.oposicionesjava.dto.ReviewStatus;
import es.jualas.oposicionesjava.repository.ExamTrackRepository;
import es.jualas.oposicionesjava.repository.GroupRepository;
import es.jualas.oposicionesjava.repository.QuestionRepository;
import es.jualas.oposicionesjava.repository.TrackSyllabusItemRepository;
import es.jualas.oposicionesjava.repository.TrainerTrackEntitlementRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QuestionBankService {

	private static final int NO_TRACK = -1;

	private final UserRepository users;
	private final QuestionRepository questions;
	private final GroupRepository groups;
	private final ExamTrackRepository tracks;
	private final TrainerTrackEntitlementRepository entitlements;
	private final TrackSyllabusItemRepository syllabusItems;

	public QuestionBankService(
			UserRepository users,
			QuestionRepository questions,
			GroupRepository groups,
			ExamTrackRepository tracks,
			TrainerTrackEntitlementRepository entitlements,
			TrackSyllabusItemRepository syllabusItems) {
		this.users = users;
		this.questions = questions;
		this.groups = groups;
		this.tracks = tracks;
		this.entitlements = entitlements;
		this.syllabusItems = syllabusItems;
	}

	@Transactional(readOnly = true)
	public List<QuestionOut> list(Integer userId, Boolean pendingReview, Integer trackId) {
		User actor = requireReviewer(userId);
		Set<Integer> allowedTracks = actor.getRole() == UserRole.formador
			? entitlements.findTrackIdsByTrainerId(actor.getId())
			: Set.of();
		return toOut(questions.findAllNewestFirst().stream()
			.filter(q -> !q.isDiscarded())
			.filter(q -> canAccess(actor, q, allowedTracks))
			.filter(q -> pendingReview == null || Boolean.TRUE.equals(q.getPendingReview()) == pendingReview)
			.filter(q -> trackId == null || (q.getTrack() != null && trackId.equals(q.getTrack().getId())))
			.toList());
	}

	@Transactional(readOnly = true)
	public QuestionPageOut reviewQueue(
			Integer userId,
			ReviewStatus status,
			Integer trackId,
			QuestionSource source,
			int page,
			int size) {
		User actor = requireReviewer(userId);
		boolean admin = actor.getRole() == UserRole.administrador;
		Set<Integer> allowedTracks = admin ? Set.of() : entitlements.findTrackIdsByTrainerId(actor.getId());
		Page<Question> found = questions.findReviewQueue(
			admin,
			actor.getId(),
			allowedTracks.isEmpty() ? Set.of(NO_TRACK) : allowedTracks,
			trackId == null ? NO_TRACK : trackId,
			source == null ? EnumSet.allOf(QuestionSource.class) : EnumSet.of(source),
			switch (status) {
				case pending, discarded -> List.of(true);
				case approved -> List.of(false);
				case all -> List.of(true, false);
			},
			switch (status) {
				case pending, approved -> List.of(false);
				case discarded -> List.of(true);
				case all -> List.of(true, false);
			},
			PageRequest.of(page, size));
		return new QuestionPageOut(toOut(found.getContent()), found.getTotalElements(), page, size);
	}

	@Transactional
	public QuestionOut review(Integer userId, Integer questionId, QuestionReviewPatch body) {
		Question question = requireReviewable(userId, questionId);
		question.review(Boolean.TRUE.equals(body.pendingReview()), Boolean.TRUE.equals(body.discarded()));
		return toOut(List.of(questions.save(question))).getFirst();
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
			: TrackAssignments.requireAssignable(tracks, entitlements, trainer, body.trackId());
		Question saved = questions.save(Question.create(
			body.text(),
			body.options(),
			body.correctIndex(),
			body.articleRef(),
			body.source(),
			Boolean.TRUE.equals(body.pendingReview()),
			group,
			track));
		return QuestionOut.from(saved, null);
	}

	@Transactional
	public QuestionOut changeTopic(Integer userId, Integer questionId, String syllabusUid) {
		Question question = requireReviewable(userId, questionId);
		if (syllabusUid != null
				&& (question.getTrack() == null
					|| !syllabusItems.existsCurrentTopic(question.getTrack().getId(), syllabusUid))) {
			throw new TopicNotValidException("Ese tema no está en el temario de la oposición");
		}
		question.assignTopic(syllabusUid);
		return toOut(List.of(questions.save(question))).getFirst();
	}

	private Question requireReviewable(Integer userId, Integer questionId) {
		User actor = requireReviewer(userId);
		Question question = questions.findDetailedById(questionId).orElseThrow(QuestionNotFoundException::new);
		if (actor.getRole() == UserRole.formador
				&& !canAccess(actor, question, entitlements.findTrackIdsByTrainerId(actor.getId()))) {
			throw new QuestionNotFoundException();
		}
		return question;
	}

	private List<QuestionOut> toOut(List<Question> rows) {
		Set<Integer> trackIds = new HashSet<>();
		Set<String> uids = new HashSet<>();
		for (Question row : rows) {
			if (row.getTrack() != null && row.getSyllabusUid() != null) {
				trackIds.add(row.getTrack().getId());
				uids.add(row.getSyllabusUid());
			}
		}
		Map<String, String> titles = new HashMap<>();
		if (!uids.isEmpty()) {
			for (var item : syllabusItems.findTitles(trackIds, uids)) {
				String prefix = item.getBlock() == null || item.getNumber() == null
					? ""
					: item.getBlock() + "." + item.getNumber() + " ";
				titles.put(item.getTrackId() + "/" + item.getUid(), prefix + item.getTitle());
			}
		}
		return rows.stream()
			.map(row -> QuestionOut.from(
				row,
				row.getTrack() == null ? null : titles.get(row.getTrack().getId() + "/" + row.getSyllabusUid())))
			.toList();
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

