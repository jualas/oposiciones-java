package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.RefreshToken;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Integer> {

	@Query("""
		select t from RefreshToken t
		join fetch t.user
		where t.tokenHash = :tokenHash
		""")
	Optional<RefreshToken> findByTokenHashWithUser(@Param("tokenHash") String tokenHash);

	@Modifying
	@Query("""
		update RefreshToken t
		set t.revokedAt = coalesce(t.revokedAt, :now)
		where t.familyId = :familyId
		""")
	int revokeFamily(@Param("familyId") String familyId, @Param("now") LocalDateTime now);
}
