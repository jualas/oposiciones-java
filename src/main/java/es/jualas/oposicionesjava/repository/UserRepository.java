package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Integer> {

	Optional<User> findByEmail(String email);

	boolean existsByEmail(String email);

	boolean existsByConvocatoriaId(String convocatoriaId);
}
