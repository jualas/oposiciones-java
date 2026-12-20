package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.ExamTrack;
import es.jualas.oposicionesjava.domain.Group;
import es.jualas.oposicionesjava.domain.Syllabus;
import es.jualas.oposicionesjava.domain.SyllabusItem;
import es.jualas.oposicionesjava.domain.SyllabusItemSchedule;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.dto.ScheduleCreated;
import es.jualas.oposicionesjava.dto.SyllabusCreate;
import es.jualas.oposicionesjava.dto.SyllabusItemCreate;
import es.jualas.oposicionesjava.dto.SyllabusItemOut;
import es.jualas.oposicionesjava.dto.SyllabusItemPatch;
import es.jualas.oposicionesjava.dto.SyllabusOut;
import es.jualas.oposicionesjava.dto.SyllabusPatch;
import es.jualas.oposicionesjava.dto.SyllabusScheduleIn;
import es.jualas.oposicionesjava.repository.ExamTrackRepository;
import es.jualas.oposicionesjava.repository.GroupRepository;
import es.jualas.oposicionesjava.repository.SyllabusItemRepository;
import es.jualas.oposicionesjava.repository.SyllabusItemScheduleRepository;
import es.jualas.oposicionesjava.repository.SyllabusRepository;
import es.jualas.oposicionesjava.repository.TrainerTrackEntitlementRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SyllabusTrainerService {

	private final UserRepository users;
	private final GroupRepository groups;
	private final SyllabusRepository syllabi;
	private final SyllabusItemRepository items;
	private final SyllabusItemScheduleRepository schedules;
	private final ExamTrackRepository tracks;
	private final TrainerTrackEntitlementRepository entitlements;

	public SyllabusTrainerService(
			UserRepository users,
			GroupRepository groups,
			SyllabusRepository syllabi,
			SyllabusItemRepository items,
			SyllabusItemScheduleRepository schedules,
			ExamTrackRepository tracks,
			TrainerTrackEntitlementRepository entitlements) {
		this.users = users;
		this.groups = groups;
		this.syllabi = syllabi;
		this.items = items;
		this.schedules = schedules;
		this.tracks = tracks;
		this.entitlements = entitlements;
	}

	@Transactional
	public SyllabusOut create(Integer userId, Integer groupId, SyllabusCreate body) {
		User trainer = TrainerAccess.requireFormador(users, userId);
		Group group = ownedGroup(trainer.getId(), groupId);
		ExamTrack track = body.trackId() == null
			? null
			: TrackAssignments.requireAssignable(tracks, entitlements, trainer.getId(), body.trackId());
		Syllabus saved = syllabi.save(Syllabus.create(group, body.title().trim(), track));
		return SyllabusOut.from(saved);
	}

	@Transactional(readOnly = true)
	public List<SyllabusOut> list(Integer userId, Integer groupId) {
		User trainer = TrainerAccess.requireFormador(users, userId);
		ownedGroup(trainer.getId(), groupId);
		return syllabi.findByGroupIdFetched(groupId).stream().map(SyllabusOut::from).toList();
	}

	@Transactional
	public SyllabusOut patch(Integer userId, Integer syllabusId, SyllabusPatch body) {
		User trainer = TrainerAccess.requireFormador(users, userId);
		Syllabus syllabus = ownedSyllabus(trainer.getId(), syllabusId);
		if (body.title() != null) {
			syllabus.setTitle(body.title().trim());
		}
		if (body.trackId() != null) {
			syllabus.setTrack(TrackAssignments.requireAssignable(tracks, entitlements, trainer.getId(), body.trackId()));
		}
		return SyllabusOut.from(syllabus);
	}

	@Transactional
	public SyllabusItemOut createItem(Integer userId, Integer syllabusId, SyllabusItemCreate body) {
		User trainer = TrainerAccess.requireFormador(users, userId);
		Syllabus syllabus = ownedSyllabus(trainer.getId(), syllabusId);
		SyllabusItem saved = items.save(SyllabusItem.create(
			syllabus,
			body.title().trim(),
			body.body(),
			body.sortOrder()));
		return SyllabusItemOut.from(saved);
	}

	@Transactional(readOnly = true)
	public List<SyllabusItemOut> listItems(Integer userId, Integer syllabusId) {
		User trainer = TrainerAccess.requireFormador(users, userId);
		ownedSyllabus(trainer.getId(), syllabusId);
		return items.findBySyllabus_IdOrderBySortOrderAscIdAsc(syllabusId).stream()
			.map(SyllabusItemOut::from)
			.toList();
	}

	@Transactional
	public SyllabusItemOut patchItem(Integer userId, Integer itemId, SyllabusItemPatch body) {
		User trainer = TrainerAccess.requireFormador(users, userId);
		SyllabusItem item = ownedItem(trainer.getId(), itemId);
		if (body.title() != null) {
			item.setTitle(body.title().trim());
		}
		if (body.body() != null) {
			item.setBody(body.body());
		}
		if (body.sortOrder() != null) {
			item.setSortOrder(body.sortOrder());
		}
		return SyllabusItemOut.from(item);
	}

	@Transactional
	public void deleteItem(Integer userId, Integer itemId) {
		User trainer = TrainerAccess.requireFormador(users, userId);
		SyllabusItem item = ownedItem(trainer.getId(), itemId);
		items.delete(item);
	}

	@Transactional
	public ScheduleCreated setSchedule(Integer userId, Integer itemId, SyllabusScheduleIn body) {
		User trainer = TrainerAccess.requireFormador(users, userId);
		SyllabusItem item = ownedItem(trainer.getId(), itemId);
		Group group = item.getSyllabus().getGroup();
		LocalDateTime opensAt = parseOpensAt(body.opensAt());
		SyllabusItemSchedule existing = schedules.findByItem_IdAndGroup_Id(item.getId(), group.getId()).orElse(null);
		if (existing != null) {
			existing.setOpensAt(opensAt);
			return new ScheduleCreated(existing.getId());
		}
		SyllabusItemSchedule saved = schedules.save(SyllabusItemSchedule.open(item, group, opensAt));
		return new ScheduleCreated(saved.getId());
	}

	private Group ownedGroup(Integer ownerId, Integer groupId) {
		Group group = groups.findDetailedById(groupId).orElseThrow(GroupNotFoundException::new);
		if (!ownerId.equals(group.getOwner().getId())) {
			throw new GroupNotFoundException();
		}
		return group;
	}

	private Syllabus ownedSyllabus(Integer ownerId, Integer syllabusId) {
		Syllabus syllabus = syllabi.findDetailedById(syllabusId).orElseThrow(SyllabusNotFoundException::new);
		if (!ownerId.equals(syllabus.getGroup().getOwner().getId())) {
			throw new SyllabusNotFoundException();
		}
		return syllabus;
	}

	private SyllabusItem ownedItem(Integer ownerId, Integer itemId) {
		SyllabusItem item = items.findDetailedById(itemId).orElseThrow(SyllabusItemNotFoundException::new);
		if (!ownerId.equals(item.getSyllabus().getGroup().getOwner().getId())) {
			throw new SyllabusItemNotFoundException();
		}
		return item;
	}

	static LocalDateTime parseOpensAt(String raw) {
		String value = raw.trim();
		try {
			return OffsetDateTime.parse(value).withOffsetSameInstant(ZoneOffset.UTC).toLocalDateTime();
		}
		catch (DateTimeParseException ignored) {
			// Sin zona: el contrato FastAPI también acepta fecha local.
		}
		try {
			return LocalDateTime.parse(value);
		}
		catch (DateTimeParseException ex) {
			throw new InvalidScheduleException();
		}
	}
}
