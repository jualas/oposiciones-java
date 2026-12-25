package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.Convocatoria;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConvocatoriaRepository extends JpaRepository<Convocatoria, Integer> {

	boolean existsByCode(String code);

	@Query("""
		SELECT c FROM Convocatoria c
		JOIN FETCH c.track t
		WHERE c.id = :id
		""")
	Optional<Convocatoria> findByIdFetched(@Param("id") Integer id);

	@Query("""
		SELECT c FROM Convocatoria c
		JOIN FETCH c.track t
		WHERE (:trackId IS NULL OR t.id = :trackId)
		  AND (:includeUnpublished = true OR (c.published = true AND t.published = true))
		ORDER BY c.year DESC, c.id DESC
		""")
	List<Convocatoria> findCatalog(
			@Param("trackId") Integer trackId,
			@Param("includeUnpublished") boolean includeUnpublished);
}
