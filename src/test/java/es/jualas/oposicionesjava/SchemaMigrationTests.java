package es.jualas.oposicionesjava;

import static org.assertj.core.api.Assertions.assertThat;

import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.repository.ExamTrackRepository;
import es.jualas.oposicionesjava.repository.GroupRepository;
import es.jualas.oposicionesjava.repository.MembershipRepository;
import es.jualas.oposicionesjava.repository.QuestionRepository;
import es.jualas.oposicionesjava.repository.SyllabusItemRepository;
import es.jualas.oposicionesjava.repository.SyllabusRepository;
import es.jualas.oposicionesjava.repository.TrainerTrackEntitlementRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import jakarta.persistence.EntityManager;
import java.util.Set;
import java.util.stream.Collectors;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
class SchemaMigrationTests {

	@Autowired
	Flyway flyway;

	@Autowired
	EntityManager entityManager;

	@Autowired
	UserRepository users;

	@Autowired
	ExamTrackRepository tracks;

	@Autowired
	GroupRepository groups;

	@Autowired
	MembershipRepository memberships;

	@Autowired
	QuestionRepository questions;

	@Autowired
	TrainerTrackEntitlementRepository entitlements;

	@Autowired
	SyllabusRepository syllabi;

	@Autowired
	SyllabusItemRepository syllabusItems;

	@Test
	void flywayAppliesFromScratchAndJpaValidatesAllEntities() {
		assertThat(flyway.info().current().getVersion().toString()).isEqualTo("9");

		Set<String> entityNames = entityManager.getMetamodel()
			.getEntities()
			.stream()
			.map(type -> type.getJavaType().getSimpleName())
			.collect(Collectors.toSet());
		assertThat(entityNames).containsExactlyInAnyOrder(
			"ExamTrack",
			"User",
			"Group",
			"Membership",
			"Question",
			"Attempt",
			"TrainerTrackEntitlement",
			"Syllabus",
			"SyllabusItem",
			"SyllabusItemSchedule",
			"UserConvocatoriaEvent",
			"ContentPackage",
			"TrackSyllabus",
			"TrackSyllabusItem",
			"ApiToken",
			"RefreshToken",
			"Convocatoria",
			"ConvocatoriaMilestone",
			"UserConvocatoria");

		// El grupo de demostración la usa, así que sigue publicada.
		assertThat(tracks.findBySlug("constitucion-tronco-comun")).isPresent().get().extracting(t -> t.isPublished()).isEqualTo(true);
		assertThat(users.findByEmail("formador@example.com")).isPresent()
			.get()
			.extracting(user -> user.getRole())
			.isEqualTo(UserRole.formador);
		assertThat(users.findByEmail("opositor@example.com")).isPresent();
		assertThat(users.findByEmail("admin@example.com")).isPresent();
		assertThat(users.count()).isEqualTo(3);
		assertThat(groups.count()).isEqualTo(1);
		assertThat(memberships.count()).isEqualTo(1);
		assertThat(questions.count()).isEqualTo(4);
		assertThat(entitlements.count()).isEqualTo(1);
		assertThat(syllabi.count()).isEqualTo(1);
		assertThat(syllabusItems.count()).isEqualTo(1);
	}
}
