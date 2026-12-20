package es.jualas.oposicionesjava.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import es.jualas.oposicionesjava.domain.AdministrationLevel;
import es.jualas.oposicionesjava.domain.ExamTrack;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.dto.ExamTrackOut;
import es.jualas.oposicionesjava.repository.ExamTrackRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ExamTrackServiceTest {

	@Mock
	UserRepository users;

	@Mock
	ExamTrackRepository tracks;

	ExamTrackService service;

	@BeforeEach
	void setUp() {
		service = new ExamTrackService(users, tracks);
	}

	@Test
	void opositorSeesTracksOfOwnGroups() {
		User opositor = user(2, UserRole.opositor);
		ExamTrack track = track();
		when(users.findById(2)).thenReturn(Optional.of(opositor));
		when(tracks.findForMember(2)).thenReturn(List.of(track));

		assertThat(service.list(2)).singleElement().satisfies(out -> {
			assertThat(out.slug()).isEqualTo("constitucion-tronco-comun");
			assertThat(out.profileMetadata()).containsEntry("mvp", true);
		});
	}

	@Test
	void formadorSeesPublishedEntitlements() {
		User formador = user(1, UserRole.formador);
		ExamTrack track = track();
		when(users.findById(1)).thenReturn(Optional.of(formador));
		when(tracks.findPublishedForTrainer(1)).thenReturn(List.of(track));

		assertThat(service.list(1)).extracting(ExamTrackOut::slug).containsExactly("constitucion-tronco-comun");
	}

	@Test
	void adminSeesWholeCatalog() {
		User admin = user(3, UserRole.administrador);
		ExamTrack track = track();
		when(users.findById(3)).thenReturn(Optional.of(admin));
		when(tracks.findAllByOrderByTitleAsc()).thenReturn(List.of(track));

		assertThat(service.list(3)).hasSize(1);
	}

	private static User user(int id, UserRole role) {
		User user = User.newOpositor("u" + id + "@example.com", "hash", "Demo");
		ReflectionTestUtils.setField(user, "id", id);
		ReflectionTestUtils.setField(user, "role", role);
		return user;
	}

	private static ExamTrack track() {
		ExamTrack track = org.mockito.Mockito.mock(ExamTrack.class);
		when(track.getId()).thenReturn(1);
		when(track.getSlug()).thenReturn("constitucion-tronco-comun");
		when(track.getTitle()).thenReturn("Constitución");
		when(track.getAdministrationLevel()).thenReturn(AdministrationLevel.estatal);
		when(track.isPublished()).thenReturn(true);
		when(track.getMetadata()).thenReturn(Map.of("mvp", true));
		when(track.getCreatedAt()).thenReturn(null);
		return track;
	}
}
