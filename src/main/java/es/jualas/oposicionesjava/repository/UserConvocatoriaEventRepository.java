package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.domain.UserConvocatoriaEvent;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserConvocatoriaEventRepository extends JpaRepository<UserConvocatoriaEvent, Integer> {

	List<UserConvocatoriaEvent> findByUserOrderByRecordedAtDesc(User user);
}
