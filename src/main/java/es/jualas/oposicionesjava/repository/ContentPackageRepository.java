package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.ContentPackage;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ContentPackageRepository extends JpaRepository<ContentPackage, Integer> {

	Optional<ContentPackage> findByPackageId(String packageId);
}
