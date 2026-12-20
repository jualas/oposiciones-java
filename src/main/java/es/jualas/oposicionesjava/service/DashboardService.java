package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.Group;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.dto.TrainerStatsGroup;
import es.jualas.oposicionesjava.repository.AttemptRepository;
import es.jualas.oposicionesjava.repository.GroupRepository;
import es.jualas.oposicionesjava.repository.MembershipRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

	private final UserRepository users;
	private final GroupRepository groups;
	private final MembershipRepository memberships;
	private final AttemptRepository attempts;

	public DashboardService(
			UserRepository users,
			GroupRepository groups,
			MembershipRepository memberships,
			AttemptRepository attempts) {
		this.users = users;
		this.groups = groups;
		this.memberships = memberships;
		this.attempts = attempts;
	}

	@Transactional(readOnly = true)
	public List<TrainerStatsGroup> trainerSummary(Integer userId) {
		User trainer = TrainerAccess.requireFormador(users, userId);
		List<TrainerStatsGroup> result = new ArrayList<>();
		for (Group group : groups.findOwnedBy(trainer.getId())) {
			result.add(GroupAggregates.trainerGroup(group, memberships, attempts));
		}
		return result;
	}

	static double accuracy(long correct, long total) {
		return GroupAggregates.accuracy(correct, total);
	}
}
