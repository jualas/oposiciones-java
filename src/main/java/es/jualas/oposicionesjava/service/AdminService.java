package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.ExamTrack;
import es.jualas.oposicionesjava.domain.Group;
import es.jualas.oposicionesjava.domain.TrainerTrackEntitlement;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.domain.UserConvocatoriaEvent;
import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.dto.AdminTrainerStatsGroup;
import es.jualas.oposicionesjava.dto.EntitlementCreate;
import es.jualas.oposicionesjava.dto.ExamTrackAdminCreate;
import es.jualas.oposicionesjava.dto.ExamTrackOut;
import es.jualas.oposicionesjava.dto.ExamTrackUpdate;
import es.jualas.oposicionesjava.dto.TrainerTrackEntitlementAdminOut;
import es.jualas.oposicionesjava.dto.TrainerTrackEntitlementOut;
import es.jualas.oposicionesjava.dto.UserConvocatoriaPatch;
import es.jualas.oposicionesjava.dto.UserOut;
import es.jualas.oposicionesjava.repository.AttemptRepository;
import es.jualas.oposicionesjava.repository.ExamTrackRepository;
import es.jualas.oposicionesjava.repository.GroupRepository;
import es.jualas.oposicionesjava.repository.MembershipRepository;
import es.jualas.oposicionesjava.repository.TrainerTrackEntitlementRepository;
import es.jualas.oposicionesjava.repository.UserConvocatoriaEventRepository;
import es.jualas.oposicionesjava.repository.UserConvocatoriaRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminService {

	private final UserRepository users;
	private final ExamTrackRepository tracks;
	private final TrainerTrackEntitlementRepository entitlements;
	private final GroupRepository groups;
	private final MembershipRepository memberships;
	private final AttemptRepository attempts;
	private final UserConvocatoriaEventRepository convocatoriaEvents;
	private final UserConvocatoriaRepository userConvocatorias;

	public AdminService(
			UserRepository users,
			ExamTrackRepository tracks,
			TrainerTrackEntitlementRepository entitlements,
			GroupRepository groups,
			MembershipRepository memberships,
			AttemptRepository attempts,
			UserConvocatoriaEventRepository convocatoriaEvents,
			UserConvocatoriaRepository userConvocatorias) {
		this.users = users;
		this.tracks = tracks;
		this.entitlements = entitlements;
		this.groups = groups;
		this.memberships = memberships;
		this.attempts = attempts;
		this.convocatoriaEvents = convocatoriaEvents;
		this.userConvocatorias = userConvocatorias;
	}

	@Transactional
	public ExamTrackOut createTrack(Integer adminId, ExamTrackAdminCreate body) {
		AdminAccess.requireAdmin(users, adminId);
		if (tracks.existsBySlug(body.slug())) {
			throw new SlugAlreadyExistsException();
		}
		try {
			ExamTrack saved = tracks.save(ExamTrack.create(
				body.slug(),
				body.title(),
				body.administrationLevel(),
				Boolean.TRUE.equals(body.published()),
				body.profileMetadata()));
			return ExamTrackOut.from(saved);
		}
		catch (DataIntegrityViolationException ex) {
			throw new SlugAlreadyExistsException();
		}
	}

	@Transactional
	public ExamTrackOut patchTrack(Integer adminId, Integer trackId, ExamTrackUpdate body) {
		AdminAccess.requireAdmin(users, adminId);
		ExamTrack track = tracks.findById(trackId).orElseThrow(TrackMissingException::new);
		if (body.title() != null) {
			track.setTitle(body.title().trim());
		}
		if (body.administrationLevel() != null) {
			track.setAdministrationLevel(body.administrationLevel());
		}
		if (body.published() != null) {
			track.setPublished(body.published());
		}
		if (body.profileMetadata() != null) {
			track.setMetadata(body.profileMetadata());
		}
		return ExamTrackOut.from(track);
	}

	@Transactional(readOnly = true)
	public List<TrainerTrackEntitlementAdminOut> listEntitlements(Integer adminId) {
		AdminAccess.requireAdmin(users, adminId);
		return entitlements.findAllFetched().stream().map(TrainerTrackEntitlementAdminOut::from).toList();
	}

	@Transactional
	public TrainerTrackEntitlementOut grant(Integer adminId, EntitlementCreate body) {
		User admin = AdminAccess.requireAdmin(users, adminId);
		User trainer = users.findByEmail(body.trainerEmail()).orElse(null);
		if (trainer == null || trainer.getRole() != UserRole.formador) {
			throw new TrainerNotFoundException();
		}
		ExamTrack track = tracks.findById(body.trackId()).orElseThrow(TrackMissingException::new);
		if (entitlements.existsByTrainer_IdAndTrack_Id(trainer.getId(), track.getId())) {
			throw new EntitlementAlreadyGrantedException();
		}
		try {
			TrainerTrackEntitlement saved = entitlements.save(TrainerTrackEntitlement.grant(trainer, track, admin));
			return TrainerTrackEntitlementOut.from(saved);
		}
		catch (DataIntegrityViolationException ex) {
			throw new EntitlementAlreadyGrantedException();
		}
	}

	@Transactional
	public void revoke(Integer adminId, Integer trainerId, Integer trackId) {
		AdminAccess.requireAdmin(users, adminId);
		TrainerTrackEntitlement row = entitlements.findByTrainer_IdAndTrack_Id(trainerId, trackId)
			.orElseThrow(EntitlementNotFoundException::new);
		entitlements.delete(row);
	}

	@Transactional(readOnly = true)
	public List<AdminTrainerStatsGroup> trainerStats(Integer adminId) {
		AdminAccess.requireAdmin(users, adminId);
		List<AdminTrainerStatsGroup> result = new ArrayList<>();
		for (Group group : groups.findAllOrderedForAdmin()) {
			result.add(GroupAggregates.adminGroup(group, memberships, attempts, userConvocatorias));
		}
		return result;
	}

	@Transactional
	public UserOut setConvocatoria(Integer adminId, Integer userId, UserConvocatoriaPatch body) {
		AdminAccess.requireAdmin(users, adminId);
		User user = users.findById(userId).orElseThrow(UserMissingException::new);
		if (!user.isOpositor()) {
			throw new ConvocatoriaNotOpositorException();
		}
		String previous = user.getConvocatoriaId();
		if (user.applyConvocatoria(body.convocatoriaId())) {
			convocatoriaEvents.save(UserConvocatoriaEvent.record(user, previous, user.getConvocatoriaId(), "admin"));
		}
		return UserOut.from(user);
	}
}
