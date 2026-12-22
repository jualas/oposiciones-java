package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.Syllabus;
import es.jualas.oposicionesjava.domain.SyllabusItem;
import es.jualas.oposicionesjava.domain.SyllabusItemSchedule;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.dto.SyllabusVisibleBlock;
import es.jualas.oposicionesjava.dto.SyllabusVisibleItemOut;
import es.jualas.oposicionesjava.repository.MembershipRepository;
import es.jualas.oposicionesjava.repository.SyllabusItemRepository;
import es.jualas.oposicionesjava.repository.SyllabusItemScheduleRepository;
import es.jualas.oposicionesjava.repository.SyllabusRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SyllabusVisibleService {

	private final UserRepository users;
	private final MembershipRepository memberships;
	private final SyllabusRepository syllabi;
	private final SyllabusItemRepository items;
	private final SyllabusItemScheduleRepository schedules;

	public SyllabusVisibleService(
			UserRepository users,
			MembershipRepository memberships,
			SyllabusRepository syllabi,
			SyllabusItemRepository items,
			SyllabusItemScheduleRepository schedules) {
		this.users = users;
		this.memberships = memberships;
		this.syllabi = syllabi;
		this.items = items;
		this.schedules = schedules;
	}

	@Transactional(readOnly = true)
	public List<SyllabusVisibleBlock> visible(Integer userId, Integer groupId) {
		return visible(userId, groupId, null);
	}

	@Transactional(readOnly = true)
	public List<SyllabusVisibleBlock> visible(Integer userId, Integer groupId, UserRole activeRole) {
		User user = ActiveUsers.require(users, userId);
		UserRole effective = (user.getRole() == UserRole.administrador && activeRole != null)
			? activeRole
			: user.getRole();
		if (effective == UserRole.administrador) {
			throw new SyllabusAdminForbiddenException();
		}
		if (!memberships.existsByUser_IdAndGroup_Id(userId, groupId)) {
			throw new NotGroupMemberException();
		}
		LocalDateTime now = LocalDateTime.now();
		List<SyllabusVisibleBlock> blocks = new ArrayList<>();
		for (Syllabus syllabus : syllabi.findByGroup_Id(groupId)) {
			List<SyllabusVisibleItemOut> visibleItems = new ArrayList<>();
			for (SyllabusItem item : items.findBySyllabus_IdOrderBySortOrderAscIdAsc(syllabus.getId())) {
				SyllabusItemSchedule schedule = schedules
					.findByItem_IdAndGroup_Id(item.getId(), groupId)
					.orElse(null);
				if (schedule != null && !schedule.getOpensAt().isAfter(now)) {
					visibleItems.add(SyllabusVisibleItemOut.from(item, schedule.getOpensAt()));
				}
			}
			if (!visibleItems.isEmpty()) {
				blocks.add(new SyllabusVisibleBlock(syllabus.getId(), syllabus.getTitle(), List.copyOf(visibleItems)));
			}
		}
		return blocks;
	}
}
