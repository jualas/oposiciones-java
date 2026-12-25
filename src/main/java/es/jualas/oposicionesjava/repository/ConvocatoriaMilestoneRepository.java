package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.ConvocatoriaMilestone;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConvocatoriaMilestoneRepository extends JpaRepository<ConvocatoriaMilestone, Integer> {

	@Query("""
		SELECT m FROM ConvocatoriaMilestone m
		WHERE m.convocatoria.id IN :convocatoriaIds
		ORDER BY m.convocatoria.id ASC, m.sortOrder ASC, m.startsAt ASC NULLS LAST, m.id ASC
		""")
	List<ConvocatoriaMilestone> findByConvocatoriaIdsOrdered(@Param("convocatoriaIds") Collection<Integer> convocatoriaIds);

	@Query("""
		SELECT m FROM ConvocatoriaMilestone m
		WHERE m.convocatoria.id = :convocatoriaId
		ORDER BY m.sortOrder ASC, m.startsAt ASC NULLS LAST, m.id ASC
		""")
	List<ConvocatoriaMilestone> findByConvocatoriaIdOrdered(@Param("convocatoriaId") Integer convocatoriaId);

	@Query("""
		SELECT m FROM ConvocatoriaMilestone m
		WHERE m.id = :id AND m.convocatoria.id = :convocatoriaId
		""")
	Optional<ConvocatoriaMilestone> findByIdAndConvocatoriaId(
			@Param("id") Integer id,
			@Param("convocatoriaId") Integer convocatoriaId);
}
