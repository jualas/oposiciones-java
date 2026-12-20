package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.Attempt;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AttemptRepository extends JpaRepository<Attempt, Integer> {

	@Query("""
		select a from Attempt a
		join fetch a.question
		where a.user.id = :userId
		order by a.createdAt desc, a.id desc
		""")
	List<Attempt> findMine(@Param("userId") Integer userId);

	@Query("""
		select a.user.id, count(a), coalesce(sum(case when a.correct = true then 1 else 0 end), 0)
		from Attempt a
		where a.user.id in :userIds
		group by a.user.id
		""")
	List<Object[]> countByUserIds(@Param("userIds") List<Integer> userIds);

	@Query("""
		select q.articleRef, count(a)
		from Attempt a
		join a.question q
		where a.user.id in :userIds
		  and a.correct = false
		  and q.articleRef is not null
		group by q.articleRef
		order by count(a) desc, q.articleRef
		""")
	List<Object[]> weakArticles(@Param("userIds") List<Integer> userIds, Pageable pageable);
}
