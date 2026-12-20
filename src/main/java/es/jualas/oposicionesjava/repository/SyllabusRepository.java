package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.Syllabus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SyllabusRepository extends JpaRepository<Syllabus, Integer> {

	List<Syllabus> findByGroup_Id(Integer groupId);

	@Query("""
		select s from Syllabus s
		join fetch s.group g
		join fetch g.owner
		left join fetch s.track
		where s.id = :id
		""")
	Optional<Syllabus> findDetailedById(@Param("id") Integer id);

	@Query("""
		select s from Syllabus s
		join fetch s.group
		left join fetch s.track
		where s.group.id = :groupId
		order by s.id
		""")
	List<Syllabus> findByGroupIdFetched(@Param("groupId") Integer groupId);
}
