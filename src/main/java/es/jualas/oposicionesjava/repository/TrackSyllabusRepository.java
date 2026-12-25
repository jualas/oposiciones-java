package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.TrackSyllabus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrackSyllabusRepository extends JpaRepository<TrackSyllabus, Integer> {

	Optional<TrackSyllabus> findByTrack_IdAndVersion(Integer trackId, String version);

	List<TrackSyllabus> findByTrack_IdOrderByIdDesc(Integer trackId);
}
