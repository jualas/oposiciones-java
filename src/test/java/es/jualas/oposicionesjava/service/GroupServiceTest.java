package es.jualas.oposicionesjava.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import es.jualas.oposicionesjava.domain.Group;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.dto.GroupUpdate;
import es.jualas.oposicionesjava.repository.ExamTrackRepository;
import es.jualas.oposicionesjava.repository.GroupRepository;
import es.jualas.oposicionesjava.repository.MembershipRepository;
import es.jualas.oposicionesjava.repository.TrainerTrackEntitlementRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class GroupServiceTest {

	@Mock
	UserRepository users;

	@Mock
	GroupRepository groups;

	@Mock
	MembershipRepository memberships;

	@Mock
	ExamTrackRepository tracks;

	@Mock
	TrainerTrackEntitlementRepository entitlements;

	GroupService service;
	User trainer;

	@BeforeEach
	void setUp() {
		service = new GroupService(users, groups, memberships, tracks, entitlements);
		trainer = formador(1);
		when(users.findById(1)).thenReturn(Optional.of(trainer));
	}

	@Test
	void foreignGroupLooksMissing() {
		User other = formador(9);
		Group foreign = Group.create("Ajeno", null, "Etiqueta", null, other);
		ReflectionTestUtils.setField(foreign, "id", 44);
		when(groups.findDetailedById(44)).thenReturn(Optional.of(foreign));

		assertThatThrownBy(() -> service.update(1, 44, new GroupUpdate("Nuevo", null, null, null)))
			.isInstanceOf(GroupNotFoundException.class)
			.hasMessage("Grupo no encontrado");
	}

	private static User formador(int id) {
		User user = User.newOpositor("formador-" + id + "@example.com", "hash", "Formador");
		ReflectionTestUtils.setField(user, "id", id);
		ReflectionTestUtils.setField(user, "role", es.jualas.oposicionesjava.domain.UserRole.formador);
		return user;
	}
}
