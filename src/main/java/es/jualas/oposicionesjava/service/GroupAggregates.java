package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.Group;
import es.jualas.oposicionesjava.domain.Membership;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.dto.AdminTrainerStatsGroup;
import es.jualas.oposicionesjava.dto.TrainerStatsGroup;
import es.jualas.oposicionesjava.dto.TrainerStatsUser;
import es.jualas.oposicionesjava.repository.AttemptRepository;
import es.jualas.oposicionesjava.repository.MembershipRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.PageRequest;

final class GroupAggregates {

	private GroupAggregates() {
	}

	static TrainerStatsGroup trainerGroup(
			Group group,
			MembershipRepository memberships,
			AttemptRepository attempts) {
		Snapshot snapshot = snapshot(group, memberships, attempts);
		return new TrainerStatsGroup(
			group.getId(),
			group.getName(),
			snapshot.members(),
			snapshot.weakArticles());
	}

	static AdminTrainerStatsGroup adminGroup(
			Group group,
			MembershipRepository memberships,
			AttemptRepository attempts) {
		Snapshot snapshot = snapshot(group, memberships, attempts);
		User owner = group.getOwner();
		return new AdminTrainerStatsGroup(
			group.getId(),
			group.getName(),
			snapshot.members(),
			snapshot.weakArticles(),
			owner == null ? null : owner.getId(),
			owner == null ? "" : owner.getEmail());
	}

	static double accuracy(long correct, long total) {
		if (total == 0) {
			return 0.0;
		}
		return BigDecimal.valueOf(correct)
			.divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_EVEN)
			.doubleValue();
	}

	private static Snapshot snapshot(
			Group group,
			MembershipRepository memberships,
			AttemptRepository attempts) {
		List<Membership> members = memberships.findByGroupIdFetched(group.getId());
		List<Integer> memberIds = members.stream()
			.map(membership -> membership.getUser().getId())
			.toList();
		Map<Integer, long[]> counts = counts(memberIds, attempts);
		List<TrainerStatsUser> stats = new ArrayList<>();
		for (Membership membership : members) {
			User member = membership.getUser();
			long[] pair = counts.getOrDefault(member.getId(), new long[] { 0, 0 });
			stats.add(new TrainerStatsUser(
				member.getId(),
				member.getEmail(),
				pair[0],
				pair[1],
				accuracy(pair[1], pair[0]),
				member.getConvocatoriaId()));
		}
		return new Snapshot(List.copyOf(stats), weakArticles(memberIds, attempts));
	}

	private static Map<Integer, long[]> counts(List<Integer> memberIds, AttemptRepository attempts) {
		Map<Integer, long[]> counts = new HashMap<>();
		if (memberIds.isEmpty()) {
			return counts;
		}
		for (Object[] row : attempts.countByUserIds(memberIds)) {
			Integer id = ((Number) row[0]).intValue();
			long total = ((Number) row[1]).longValue();
			long correct = ((Number) row[2]).longValue();
			counts.put(id, new long[] { total, correct });
		}
		return counts;
	}

	private static List<List<Object>> weakArticles(List<Integer> memberIds, AttemptRepository attempts) {
		if (memberIds.isEmpty()) {
			return List.of();
		}
		List<List<Object>> weak = new ArrayList<>();
		for (Object[] row : attempts.weakArticles(memberIds, PageRequest.of(0, 10))) {
			if (row[0] == null) {
				continue;
			}
			weak.add(List.of(String.valueOf(row[0]), ((Number) row[1]).intValue()));
		}
		return List.copyOf(weak);
	}

	private record Snapshot(List<TrainerStatsUser> members, List<List<Object>> weakArticles) {
	}
}
