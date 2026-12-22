package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.Question;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface QuestionRepository extends JpaRepository<Question, Integer> {

	List<Question> findByPendingReviewFalse();

	List<Question> findByPendingReviewFalseAndTrack_Id(Integer trackId);

	long countByPackageId(String packageId);

	@Query("""
		select q from Question q
		left join fetch q.group
		left join fetch q.track
		order by q.id desc
		""")
	List<Question> findAllNewestFirst();
}
