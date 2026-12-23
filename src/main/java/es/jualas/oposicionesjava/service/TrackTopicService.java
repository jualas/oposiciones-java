package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.ContentPackage;
import es.jualas.oposicionesjava.domain.Question;
import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.dto.PackageTopicsOut;
import es.jualas.oposicionesjava.dto.TrackTopicOut;
import es.jualas.oposicionesjava.repository.ContentPackageRepository;
import es.jualas.oposicionesjava.repository.QuestionRepository;
import es.jualas.oposicionesjava.repository.TrackSyllabusItemRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Temas del temario de una oposición y su reparto entre las preguntas de un paquete. */
@Service
public class TrackTopicService {

	private final UserRepository users;
	private final ExamTrackService tracks;
	private final TrackSyllabusItemRepository syllabusItems;
	private final ContentPackageRepository packages;
	private final QuestionRepository questions;

	public TrackTopicService(
			UserRepository users,
			ExamTrackService tracks,
			TrackSyllabusItemRepository syllabusItems,
			ContentPackageRepository packages,
			QuestionRepository questions) {
		this.users = users;
		this.tracks = tracks;
		this.syllabusItems = syllabusItems;
		this.packages = packages;
		this.questions = questions;
	}

	/** Solo de las oposiciones que la persona ya ve en su lista. */
	@Transactional(readOnly = true)
	public List<TrackTopicOut> list(Integer userId, UserRole activeRole, Integer trackId) {
		if (tracks.list(userId, activeRole).stream().noneMatch(track -> trackId.equals(track.id()))) {
			throw new TrackMissingException();
		}
		return syllabusItems.findCurrentTopics(trackId);
	}

	/**
	 * Pone tema a las preguntas del paquete que no lo tienen. Si algo no cuadra no cambia ninguna.
	 * Las que ya tienen tema se respetan: puede haberlo corregido quien revisa.
	 */
	@Transactional
	public PackageTopicsOut assign(Integer adminUserId, String packageId, Map<String, String> topics) {
		AdminAccess.requireAdmin(users, adminUserId);
		ContentPackage stored = packages.findByPackageId(packageId).orElseThrow(ContentPackageNotFoundException::new);
		Integer trackId = stored.getTrack().getId();
		for (String uid : Set.copyOf(topics.values())) {
			if (!syllabusItems.existsCurrentTopic(trackId, uid)) {
				throw new TopicNotValidException("Hay temas que no están en el temario de la oposición");
			}
		}
		Map<String, Question> byExternalId = new HashMap<>();
		for (Question question : questions.findByPackageId(packageId)) {
			byExternalId.put(question.getExternalId(), question);
		}
		if (!byExternalId.keySet().containsAll(topics.keySet())) {
			throw new TopicNotValidException("Hay preguntas que no están en el paquete");
		}
		int updated = 0;
		for (Map.Entry<String, String> entry : topics.entrySet()) {
			Question question = byExternalId.get(entry.getKey());
			if (question.getSyllabusUid() == null) {
				question.assignTopic(entry.getValue());
				updated++;
			}
		}
		return new PackageTopicsOut(packageId, trackId, updated, topics.size() - updated);
	}
}
