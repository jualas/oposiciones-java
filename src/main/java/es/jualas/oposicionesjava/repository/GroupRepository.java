package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.Group;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GroupRepository extends JpaRepository<Group, Integer> {

	@Query("""
		select g from Group g
		join fetch g.owner
		left join fetch g.track
		where g.owner.id = :ownerId
		order by g.name
		""")
	List<Group> findOwnedBy(@Param("ownerId") Integer ownerId);

	@Query("""
		select g from Group g
		join fetch g.owner
		left join fetch g.track
		where g.id = :id
		""")
	Optional<Group> findDetailedById(@Param("id") Integer id);

	@Query("""
		select g from Group g
		join fetch g.owner
		left join fetch g.track
		order by g.owner.id, g.name
		""")
	List<Group> findAllOrderedForAdmin();
}
