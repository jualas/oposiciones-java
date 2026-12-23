package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.ExamTrack;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ExamTrackRepository extends JpaRepository<ExamTrack, Integer> {

	Optional<ExamTrack> findBySlug(String slug);

	boolean existsBySlug(String slug);

	List<ExamTrack> findAllByOrderByTitleAsc();

	List<ExamTrack> findByPublishedTrueOrderByTitleAsc();

	@Query("""
		select t from ExamTrack t
		join TrainerTrackEntitlement e on e.track = t
		where e.trainer.id = :trainerId and t.published = true
		order by t.title
		""")
	List<ExamTrack> findPublishedForTrainer(@Param("trainerId") Integer trainerId);

	@Query("""
		select distinct t from Membership m
		join m.group g
		join g.track t
		where m.user.id = :userId
		order by t.title
		""")
	List<ExamTrack> findForMember(@Param("userId") Integer userId);
}
