package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.ExamTrack;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.dto.ExamTrackOut;
import es.jualas.oposicionesjava.repository.ExamTrackRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExamTrackService {

	private final UserRepository users;
	private final ExamTrackRepository tracks;

	public ExamTrackService(UserRepository users, ExamTrackRepository tracks) {
		this.users = users;
		this.tracks = tracks;
	}

	@Transactional(readOnly = true)
	public List<ExamTrackOut> list(Integer userId) {
		return list(userId, null);
	}

	@Transactional(readOnly = true)
	public List<ExamTrackOut> list(Integer userId, UserRole activeRole) {
		User user = ActiveUsers.require(users, userId);
		UserRole effective = (user.getRole() == UserRole.administrador && activeRole != null)
			? activeRole
			: user.getRole();
		List<ExamTrack> rows;
		if (effective == UserRole.administrador) {
			rows = tracks.findAllByOrderByTitleAsc();
		}
		else if (effective == UserRole.formador) {
			rows = user.getRole() == UserRole.administrador
				? tracks.findByPublishedTrueOrderByTitleAsc()
				: tracks.findPublishedForTrainer(userId);
		}
		else {
			rows = tracks.findForMember(userId);
		}
		return rows.stream().map(ExamTrackOut::from).toList();
	}
}
