package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.Question;
import es.jualas.oposicionesjava.domain.QuestionSource;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QuestionRepository extends JpaRepository<Question, Integer> {

	List<Question> findByPendingReviewFalse();

	List<Question> findByPendingReviewFalseAndTrack_Id(Integer trackId);

	List<Question> findByPendingReviewFalseAndTrack_IdAndSyllabusUid(Integer trackId, String syllabusUid);

	List<Question> findByPackageId(String packageId);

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

	/**
	 * Cola de revisión paginada. El alcance va en la consulta: un formador solo ve las preguntas de sus
	 * grupos y las de sus itinerarios. {@code trackId} -1 significa cualquiera.
	 */
	@Query(value = """
		select q from Question q
		left join fetch q.group g
		left join fetch g.owner o
		left join fetch q.track t
		where (:admin = true or o.id = :userId or (g.id is null and t.id in :allowedTracks))
		and (:trackId = -1 or t.id = :trackId)
		and q.source in :sources
		and coalesce(q.pendingReview, false) in :pending
		and q.discarded in :discarded
		order by case when q.reviewNote is null then 1 else 0 end, q.id desc
		""",
		countQuery = """
		select count(q) from Question q
		left join q.group g
		left join g.owner o
		left join q.track t
		where (:admin = true or o.id = :userId or (g.id is null and t.id in :allowedTracks))
		and (:trackId = -1 or t.id = :trackId)
		and q.source in :sources
		and coalesce(q.pendingReview, false) in :pending
		and q.discarded in :discarded
		""")
	Page<Question> findReviewQueue(
		@Param("admin") boolean admin,
		@Param("userId") Integer userId,
		@Param("allowedTracks") Collection<Integer> allowedTracks,
		@Param("trackId") int trackId,
		@Param("sources") Collection<QuestionSource> sources,
		@Param("pending") Collection<Boolean> pending,
		@Param("discarded") Collection<Boolean> discarded,
		Pageable pageable);
}

