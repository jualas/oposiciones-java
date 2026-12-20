package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.SyllabusItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SyllabusItemRepository extends JpaRepository<SyllabusItem, Integer> {

	List<SyllabusItem> findBySyllabus_IdOrderBySortOrderAscIdAsc(Integer syllabusId);

	@Query("""
		select i from SyllabusItem i
		join fetch i.syllabus s
		join fetch s.group g
		join fetch g.owner
		where i.id = :id
		""")
	Optional<SyllabusItem> findDetailedById(@Param("id") Integer id);
}
