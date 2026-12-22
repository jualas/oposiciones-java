package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.ApiToken;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ApiTokenRepository extends JpaRepository<ApiToken, Integer> {

	List<ApiToken> findByUser_IdOrderByCreatedAtDescIdDesc(Integer userId);

	Optional<ApiToken> findByIdAndUser_Id(Integer id, Integer userId);

	@Query("""
		select count(t) from ApiToken t
		where t.user.id = :userId
		  and t.revokedAt is null
		  and t.expiresAt > :now
		""")
	long countActiveByUserId(@Param("userId") Integer userId, @Param("now") LocalDateTime now);

	@Query("""
		select t from ApiToken t
		join fetch t.user
		where t.tokenHash = :tokenHash
		""")
	Optional<ApiToken> findByTokenHashWithUser(@Param("tokenHash") String tokenHash);
}
