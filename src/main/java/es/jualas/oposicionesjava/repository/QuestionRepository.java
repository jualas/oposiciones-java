package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.Question;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuestionRepository extends JpaRepository<Question, Integer> {

	List<Question> findByPendingReviewFalse();

	List<Question> findByPendingReviewFalseAndTrack_Id(Integer trackId);

	long countByPackageId(String packageId);

	@Query("""
		select q from Question q
		left join fetch q.group g
		left join fetch g.owner
		left join fetch q.track
		order by q.id desc
		""")
	List<Question> findAllNewestFirst();

	@Query("""
		select q from Question q
		left join fetch q.group g
		left join fetch g.owner
		left join fetch q.track
		where q.id = :id
		""")
	Optional<Question> findDetailedById(@Param("id") Integer id);
}

