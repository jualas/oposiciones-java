package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.TrackSyllabusItem;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrackSyllabusItemRepository extends JpaRepository<TrackSyllabusItem, Integer> {

	Optional<TrackSyllabusItem> findBySyllabus_IdAndUid(Integer syllabusId, String uid);

	long countBySyllabus_Id(Integer syllabusId);
}
