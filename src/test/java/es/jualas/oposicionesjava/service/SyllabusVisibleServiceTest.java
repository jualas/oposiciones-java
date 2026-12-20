package es.jualas.oposicionesjava.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import es.jualas.oposicionesjava.domain.Syllabus;
import es.jualas.oposicionesjava.domain.SyllabusItem;
import es.jualas.oposicionesjava.domain.SyllabusItemSchedule;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.dto.SyllabusVisibleBlock;
import es.jualas.oposicionesjava.repository.MembershipRepository;
import es.jualas.oposicionesjava.repository.SyllabusItemRepository;
import es.jualas.oposicionesjava.repository.SyllabusItemScheduleRepository;
import es.jualas.oposicionesjava.repository.SyllabusRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class SyllabusVisibleServiceTest {

	@Mock
	UserRepository users;

	@Mock
	MembershipRepository memberships;

	@Mock
	SyllabusRepository syllabi;

	@Mock
	SyllabusItemRepository items;

	@Mock
	SyllabusItemScheduleRepository schedules;

	SyllabusVisibleService service;

	@BeforeEach
	void setUp() {
		service = new SyllabusVisibleService(users, memberships, syllabi, items, schedules);
	}

	@Test
	void adminIsRejected() {
		User admin = user(1, UserRole.administrador);
		when(users.findById(1)).thenReturn(Optional.of(admin));

		assertThatThrownBy(() -> service.visible(1, 4))
			.isInstanceOf(SyllabusAdminForbiddenException.class);
	}

	@Test
	void nonMemberIsRejected() {
		User opositor = user(2, UserRole.opositor);
		when(users.findById(2)).thenReturn(Optional.of(opositor));
		when(memberships.existsByUser_IdAndGroup_Id(2, 4)).thenReturn(false);

		assertThatThrownBy(() -> service.visible(2, 4))
			.isInstanceOf(NotGroupMemberException.class);
	}

	@Test
	void onlyOpenedItemsAreVisible() {
		User opositor = user(2, UserRole.opositor);
		when(users.findById(2)).thenReturn(Optional.of(opositor));
		when(memberships.existsByUser_IdAndGroup_Id(2, 4)).thenReturn(true);

		Syllabus syllabus = org.mockito.Mockito.mock(Syllabus.class);
		when(syllabus.getId()).thenReturn(10);
		when(syllabus.getTitle()).thenReturn("Temario demo");
		when(syllabi.findByGroup_Id(4)).thenReturn(List.of(syllabus));

		SyllabusItem open = item(21, "Abierto");
		SyllabusItem closed = item(22, "Cerrado");
		when(items.findBySyllabus_IdOrderBySortOrderAscIdAsc(10)).thenReturn(List.of(open, closed));

		SyllabusItemSchedule openSchedule = schedule(LocalDateTime.now().minusDays(1));
		SyllabusItemSchedule futureSchedule = schedule(LocalDateTime.now().plusDays(2));
		when(schedules.findByItem_IdAndGroup_Id(21, 4)).thenReturn(Optional.of(openSchedule));
		when(schedules.findByItem_IdAndGroup_Id(22, 4)).thenReturn(Optional.of(futureSchedule));

		List<SyllabusVisibleBlock> blocks = service.visible(2, 4);

		assertThat(blocks).singleElement().satisfies(block -> {
			assertThat(block.syllabusTitle()).isEqualTo("Temario demo");
			assertThat(block.items()).singleElement().extracting(item -> item.title()).isEqualTo("Abierto");
		});
	}

	private static User user(int id, UserRole role) {
		User user = User.newOpositor("u" + id + "@example.com", "hash", "Demo");
		ReflectionTestUtils.setField(user, "id", id);
		ReflectionTestUtils.setField(user, "role", role);
		return user;
	}

	private static SyllabusItem item(int id, String title) {
		SyllabusItem item = org.mockito.Mockito.mock(SyllabusItem.class);
		org.mockito.Mockito.lenient().when(item.getId()).thenReturn(id);
		org.mockito.Mockito.lenient().when(item.getTitle()).thenReturn(title);
		org.mockito.Mockito.lenient().when(item.getBody()).thenReturn("cuerpo");
		return item;
	}

	private static SyllabusItemSchedule schedule(LocalDateTime opensAt) {
		SyllabusItemSchedule schedule = org.mockito.Mockito.mock(SyllabusItemSchedule.class);
		when(schedule.getOpensAt()).thenReturn(opensAt);
		return schedule;
	}
}
