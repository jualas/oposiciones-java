package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.ExamTrack;
import es.jualas.oposicionesjava.domain.Group;
import es.jualas.oposicionesjava.domain.Membership;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.dto.AddMember;
import es.jualas.oposicionesjava.dto.GroupCreate;
import es.jualas.oposicionesjava.dto.GroupOut;
import es.jualas.oposicionesjava.dto.GroupUpdate;
import es.jualas.oposicionesjava.dto.MembershipOut;
import es.jualas.oposicionesjava.repository.ExamTrackRepository;
import es.jualas.oposicionesjava.repository.GroupRepository;
import es.jualas.oposicionesjava.repository.MembershipRepository;
import es.jualas.oposicionesjava.repository.TrainerTrackEntitlementRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GroupService {

	static final String DEFAULT_SYLLABUS_LABEL = "Constitución — tronco común";

	private final UserRepository users;
	private final GroupRepository groups;
	private final MembershipRepository memberships;
	private final ExamTrackRepository tracks;
	private final TrainerTrackEntitlementRepository entitlements;

	public GroupService(
			UserRepository users,
			GroupRepository groups,
			MembershipRepository memberships,
			ExamTrackRepository tracks,
			TrainerTrackEntitlementRepository entitlements) {
		this.users = users;
		this.groups = groups;
		this.memberships = memberships;
		this.tracks = tracks;
		this.entitlements = entitlements;
	}

	@Transactional
	public GroupOut create(Integer userId, GroupCreate body) {
		User owner = TrainerAccess.requireFormador(users, userId);
		ExamTrack track = body.trackId() == null
			? null
			: TrackAssignments.requireAssignable(tracks, entitlements, owner.getId(), body.trackId());
		String label = body.syllabusLabel() == null || body.syllabusLabel().isBlank()
			? DEFAULT_SYLLABUS_LABEL
			: body.syllabusLabel();
		Group saved = groups.save(Group.create(body.name().trim(), body.description(), label, track, owner));
		return GroupOut.from(groups.findDetailedById(saved.getId()).orElse(saved));
	}

	@Transactional(readOnly = true)
	public List<GroupOut> listMine(Integer userId) {
		User owner = TrainerAccess.requireFormador(users, userId);
		return groups.findOwnedBy(owner.getId()).stream().map(GroupOut::from).toList();
	}

	@Transactional
	public GroupOut update(Integer userId, Integer groupId, GroupUpdate body) {
		User owner = TrainerAccess.requireFormador(users, userId);
		Group group = owned(owner.getId(), groupId);
		if (body.name() != null) {
			group.rename(body.name().trim());
		}
		if (body.description() != null) {
			group.setDescription(body.description());
		}
		if (body.syllabusLabel() != null) {
			group.setSyllabusLabel(body.syllabusLabel());
		}
		if (body.trackId() != null) {
			group.setTrack(TrackAssignments.requireAssignable(tracks, entitlements, owner.getId(), body.trackId()));
		}
		return GroupOut.from(group);
	}

	@Transactional
	public MembershipOut addMember(Integer userId, Integer groupId, AddMember body) {
		User owner = TrainerAccess.requireFormador(users, userId);
		Group group = owned(owner.getId(), groupId);
		User target = users.findByEmail(body.userEmail()).orElseThrow(UserMustRegisterException::new);
		if (!target.isOpositor()) {
			throw new MemberNotOpositorException();
		}
		if (memberships.existsByUser_IdAndGroup_Id(target.getId(), group.getId())) {
			throw new AlreadyMemberException();
		}
		try {
			Membership saved = memberships.save(Membership.join(target, group));
			return MembershipOut.from(saved);
		}
		catch (DataIntegrityViolationException ex) {
			throw new AlreadyMemberException();
		}
	}

	@Transactional(readOnly = true)
	public List<MembershipOut> listMembers(Integer userId, Integer groupId) {
		User owner = TrainerAccess.requireFormador(users, userId);
		owned(owner.getId(), groupId);
		return memberships.findByGroupIdFetched(groupId).stream().map(MembershipOut::from).toList();
	}

	private Group owned(Integer ownerId, Integer groupId) {
		Group group = groups.findDetailedById(groupId).orElseThrow(GroupNotFoundException::new);
		if (!ownerId.equals(group.getOwner().getId())) {
			throw new GroupNotFoundException();
		}
		return group;
	}
}
