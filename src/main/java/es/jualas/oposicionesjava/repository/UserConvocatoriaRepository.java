package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.UserConvocatoria;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserConvocatoriaRepository extends JpaRepository<UserConvocatoria, Integer> {

	boolean existsByConvocatoriaId(Integer convocatoriaId);

	boolean existsByUserIdAndConvocatoriaId(Integer userId, Integer convocatoriaId);

	@Query("""
		SELECT uc FROM UserConvocatoria uc
		JOIN FETCH uc.convocatoria c
		JOIN FETCH c.track t
		WHERE uc.user.id = :userId
		ORDER BY uc.primary DESC, uc.updatedAt DESC, uc.id DESC
		""")
	List<UserConvocatoria> findByUserIdFetched(@Param("userId") Integer userId);

	@Query("""
		SELECT uc FROM UserConvocatoria uc
		JOIN FETCH uc.convocatoria c
		JOIN FETCH c.track t
		WHERE uc.id = :id AND uc.user.id = :userId
		""")
	Optional<UserConvocatoria> findByIdAndUserIdFetched(
			@Param("id") Integer id,
			@Param("userId") Integer userId);

	@Query("""
		SELECT uc FROM UserConvocatoria uc
		WHERE uc.user.id = :userId AND uc.primary = true
		""")
	Optional<UserConvocatoria> findPrimaryByUserId(@Param("userId") Integer userId);

	@Query("""
		SELECT uc FROM UserConvocatoria uc
		JOIN FETCH uc.convocatoria c
		WHERE uc.user.id IN :userIds AND uc.primary = true
		""")
	List<UserConvocatoria> findPrimaryByUserIdsFetched(@Param("userIds") Collection<Integer> userIds);
}
