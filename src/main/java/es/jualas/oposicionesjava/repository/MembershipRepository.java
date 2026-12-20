package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.Group;
import es.jualas.oposicionesjava.domain.Membership;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MembershipRepository extends JpaRepository<Membership, Integer> {

	boolean existsByUser_IdAndGroup_Id(Integer userId, Integer groupId);

	@Query("""
		select m from Membership m
		join fetch m.user
		join fetch m.group
		where m.group.id = :groupId
		order by m.id
		""")
	List<Membership> findByGroupIdFetched(@Param("groupId") Integer groupId);

	@Query("""
		select g from Membership m
		join m.group g
		left join fetch g.track
		where m.user.id = :userId
		order by g.name
		""")
	List<Group> findGroupsByUserId(@Param("userId") Integer userId);
}
