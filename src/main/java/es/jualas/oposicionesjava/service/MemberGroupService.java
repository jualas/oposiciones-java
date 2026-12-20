package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.dto.MemberGroupOut;
import es.jualas.oposicionesjava.repository.MembershipRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberGroupService {

	private final UserRepository users;
	private final MembershipRepository memberships;

	public MemberGroupService(UserRepository users, MembershipRepository memberships) {
		this.users = users;
		this.memberships = memberships;
	}

	@Transactional(readOnly = true)
	public List<MemberGroupOut> list(Integer userId) {
		ActiveUsers.require(users, userId);
		return memberships.findGroupsByUserId(userId).stream().map(MemberGroupOut::from).toList();
	}
}
