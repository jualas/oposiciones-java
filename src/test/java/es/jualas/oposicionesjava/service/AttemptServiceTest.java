package es.jualas.oposicionesjava.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import es.jualas.oposicionesjava.domain.Attempt;
import es.jualas.oposicionesjava.domain.Question;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.dto.AttemptCreate;
import es.jualas.oposicionesjava.dto.AttemptOut;
import es.jualas.oposicionesjava.repository.AttemptRepository;
import es.jualas.oposicionesjava.repository.QuestionRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class AttemptServiceTest {

	@Mock
	UserRepository users;

	@Mock
	QuestionRepository questions;

	@Mock
	AttemptRepository attempts;

	AttemptService service;
	User user;

	@BeforeEach
	void setUp() {
		service = new AttemptService(users, questions, attempts);
		user = User.newOpositor("opositor@example.com", "hash", "Opositor demo");
		ReflectionTestUtils.setField(user, "id", 2);
		user.applyConvocatoria("TAI-DEMO");
		when(users.findById(2)).thenReturn(Optional.of(user));
	}

	@Test
	void submitMarksCorrectAndStoresConvocatoria() {
		Question question = question(11, 1, List.of("A", "B", "C"));
		when(questions.findById(11)).thenReturn(Optional.of(question));
		when(attempts.save(any(Attempt.class))).thenAnswer(invocation -> {
			Attempt attempt = invocation.getArgument(0);
			ReflectionTestUtils.setField(attempt, "id", 50);
			return attempt;
		});

		AttemptOut out = service.submit(2, new AttemptCreate(11, 1));

		assertThat(out.correct()).isTrue();
		assertThat(out.correctIndex()).isEqualTo(1);
		assertThat(out.convocatoriaId()).isEqualTo("TAI-DEMO");
		assertThat(out.questionId()).isEqualTo(11);
	}

	@Test
	void submitRejectsMissingQuestion() {
		when(questions.findById(404)).thenReturn(Optional.empty());
		assertThatThrownBy(() -> service.submit(2, new AttemptCreate(404, 0)))
			.isInstanceOf(QuestionNotFoundException.class);
		verify(attempts, never()).save(any());
	}

	@Test
	void submitRejectsIndexOutsideOptions() {
		Question question = question(11, 0, List.of("A", "B"));
		when(questions.findById(11)).thenReturn(Optional.of(question));
		assertThatThrownBy(() -> service.submit(2, new AttemptCreate(11, 2)))
			.isInstanceOf(InvalidAttemptIndexException.class);
	}

	@Test
	void mineReturnsOnlyCurrentUserHistory() {
		Question question = question(11, 0, List.of("A", "B"));
		Attempt attempt = Attempt.record(user, question, 0, "TAI-DEMO");
		ReflectionTestUtils.setField(attempt, "id", 8);
		when(attempts.findMine(2)).thenReturn(List.of(attempt));

		assertThat(service.mine(2)).singleElement().extracting(AttemptOut::id).isEqualTo(8);
	}

	private static Question question(int id, int correctIndex, List<String> options) {
		Question question = org.mockito.Mockito.mock(Question.class);
		org.mockito.Mockito.lenient().when(question.getId()).thenReturn(id);
		org.mockito.Mockito.lenient().when(question.getOptions()).thenReturn(options);
		org.mockito.Mockito.lenient().when(question.getCorrectIndex()).thenReturn(correctIndex);
		return question;
	}
}
