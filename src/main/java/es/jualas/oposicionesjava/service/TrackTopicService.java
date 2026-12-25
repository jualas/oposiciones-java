package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.ContentPackage;
import es.jualas.oposicionesjava.domain.Question;
import es.jualas.oposicionesjava.domain.TrackSyllabus;
import es.jualas.oposicionesjava.domain.TrackSyllabusItem;
import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.dto.PackageTopicsOut;
import es.jualas.oposicionesjava.dto.TrackSyllabusDiffItemOut;
import es.jualas.oposicionesjava.dto.TrackSyllabusDiffOut;
import es.jualas.oposicionesjava.dto.TrackTopicOut;
import es.jualas.oposicionesjava.repository.ContentPackageRepository;
import es.jualas.oposicionesjava.repository.QuestionRepository;
import es.jualas.oposicionesjava.repository.TrackSyllabusItemRepository;
import es.jualas.oposicionesjava.repository.TrackSyllabusRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Temas del temario de una oposición y su reparto entre las preguntas de un paquete. */
@Service
public class TrackTopicService {

	private final UserRepository users;
	private final ExamTrackService tracks;
	private final TrackSyllabusRepository syllabi;
	private final TrackSyllabusItemRepository syllabusItems;
	private final ContentPackageRepository packages;
	private final QuestionRepository questions;

	public TrackTopicService(
			UserRepository users,
			ExamTrackService tracks,
			TrackSyllabusRepository syllabi,
			TrackSyllabusItemRepository syllabusItems,
			ContentPackageRepository packages,
			QuestionRepository questions) {
		this.users = users;
		this.tracks = tracks;
		this.syllabi = syllabi;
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

	/** Compara las dos últimas versiones del temario oficial de un itinerario. */
	@Transactional(readOnly = true)
	public TrackSyllabusDiffOut diffLatestVersions(Integer userId, UserRole activeRole, Integer trackId) {
		if (tracks.list(userId, activeRole).stream().noneMatch(track -> trackId.equals(track.id()))) {
			throw new TrackMissingException();
		}
		List<TrackSyllabus> versions = syllabi.findByTrack_IdOrderByIdDesc(trackId);
		if (versions.isEmpty()) {
			return TrackSyllabusDiffOut.empty(trackId, null);
		}
		TrackSyllabus latest = versions.get(0);
		if (versions.size() < 2) {
			return TrackSyllabusDiffOut.empty(trackId, latest.getVersion());
		}
		TrackSyllabus previous = versions.get(1);
		List<TrackSyllabusItem> prevItems = syllabusItems.findBySyllabus_IdOrderBySortOrderAscIdAsc(previous.getId());
		List<TrackSyllabusItem> currItems = syllabusItems.findBySyllabus_IdOrderBySortOrderAscIdAsc(latest.getId());
		return computeDiff(trackId, previous.getVersion(), latest.getVersion(), prevItems, currItems);
	}

	static TrackSyllabusDiffOut computeDiff(
			Integer trackId,
			String fromVersion,
			String toVersion,
			List<TrackSyllabusItem> prevItems,
			List<TrackSyllabusItem> currItems) {
		Map<String, TrackSyllabusItem> prevByUid = new LinkedHashMap<>();
		for (TrackSyllabusItem item : prevItems) {
			prevByUid.put(item.getUid(), item);
		}
		Map<String, TrackSyllabusItem> currByUid = new LinkedHashMap<>();
		for (TrackSyllabusItem item : currItems) {
			currByUid.put(item.getUid(), item);
		}
		List<TrackSyllabusDiffItemOut> added = new ArrayList<>();
		List<TrackSyllabusDiffItemOut> modified = new ArrayList<>();
		List<TrackSyllabusDiffItemOut> removed = new ArrayList<>();

		for (TrackSyllabusItem curr : currItems) {
			TrackSyllabusItem prev = prevByUid.get(curr.getUid());
			if (prev == null) {
				added.add(TrackSyllabusDiffItemOut.added(curr));
			}
			else if (!Objects.equals(prev.getTitle(), curr.getTitle())
					|| !Objects.equals(prev.getBlock(), curr.getBlock())
					|| !Objects.equals(prev.getNumber(), curr.getNumber())) {
				modified.add(TrackSyllabusDiffItemOut.modified(prev, curr));
			}
		}
		for (TrackSyllabusItem prev : prevItems) {
			if (!currByUid.containsKey(prev.getUid())) {
				removed.add(TrackSyllabusDiffItemOut.removed(prev));
			}
		}
		boolean hasChanges = !added.isEmpty() || !removed.isEmpty() || !modified.isEmpty();
		return new TrackSyllabusDiffOut(trackId, fromVersion, toVersion, hasChanges, added, removed, modified);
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
