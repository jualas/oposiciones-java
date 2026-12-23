package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.TrainerTrackEntitlement;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TrainerTrackEntitlementRepository extends JpaRepository<TrainerTrackEntitlement, Integer> {

	boolean existsByTrainer_IdAndTrack_Id(Integer trainerId, Integer trackId);

	Optional<TrainerTrackEntitlement> findByTrainer_IdAndTrack_Id(Integer trainerId, Integer trackId);

	@Query("select e.track.id from TrainerTrackEntitlement e where e.trainer.id = :trainerId")
	Set<Integer> findTrackIdsByTrainerId(@Param("trainerId") Integer trainerId);

	@Query("""
		select e from TrainerTrackEntitlement e
		join fetch e.trainer
		join fetch e.track
		order by e.id
		""")
	List<TrainerTrackEntitlement> findAllFetched();
}

