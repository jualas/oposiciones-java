package es.jualas.oposicionesjava.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import es.jualas.oposicionesjava.domain.Question;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.dto.QuestionTake;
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
class PracticeServiceTest {

	@Mock
	UserRepository users;

	@Mock
	QuestionRepository questions;

	PracticeService practice;

	@BeforeEach
	void setUp() {
		practice = new PracticeService(users, questions);
		User user = User.newOpositor("opositor@example.com", "hash", "Opositor demo");
		ReflectionTestUtils.setField(user, "id", 2);
		when(users.findById(2)).thenReturn(Optional.of(user));
	}

	@Test
	void practiceSetHidesCorrectIndexAndRespectsLimit() {
		Question first = question(1, "Uno");
		Question second = question(2, "Dos");
		Question third = question(3, "Tres");
		when(questions.findByPendingReviewFalse()).thenReturn(List.of(first, second, third));

		List<QuestionTake> taken = practice.practiceSet(2, 2, null);

		assertThat(taken).hasSize(2);
		assertThat(taken).extracting(QuestionTake::id).isSubsetOf(1, 2, 3);
		assertThat(taken).allSatisfy(item -> assertThat(item.options()).isNotEmpty());
	}

	@Test
	void practiceSetFiltersByTrack() {
		Question trackQuestion = question(9, "Track");
		when(questions.findByPendingReviewFalseAndTrack_Id(7)).thenReturn(List.of(trackQuestion));

		List<QuestionTake> taken = practice.practiceSet(2, 5, 7);

		assertThat(taken).singleElement().extracting(QuestionTake::text).isEqualTo("Track");
	}

	private static Question question(int id, String text) {
		Question question = org.mockito.Mockito.mock(Question.class);
		org.mockito.Mockito.lenient().when(question.getId()).thenReturn(id);
		org.mockito.Mockito.lenient().when(question.getText()).thenReturn(text);
		org.mockito.Mockito.lenient().when(question.getOptions()).thenReturn(List.of("A", "B"));
		org.mockito.Mockito.lenient().when(question.getArticleRef()).thenReturn("Art. 1");
		return question;
	}
}
