package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.SyllabusItemSchedule;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SyllabusItemScheduleRepository extends JpaRepository<SyllabusItemSchedule, Integer> {

	Optional<SyllabusItemSchedule> findByItem_IdAndGroup_Id(Integer itemId, Integer groupId);
}
