package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.TrackSyllabusItem;
import es.jualas.oposicionesjava.dto.TrackTopicOut;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TrackSyllabusItemRepository extends JpaRepository<TrackSyllabusItem, Integer> {

	Optional<TrackSyllabusItem> findBySyllabus_IdAndUid(Integer syllabusId, String uid);

	List<TrackSyllabusItem> findBySyllabus_IdOrderBySortOrderAscIdAsc(Integer syllabusId);

	long countBySyllabus_Id(Integer syllabusId);

	/** Con varias versiones de temario gana la última cargada. */
	@Query("""
		select s.track.id as trackId, i.uid as uid, i.block as block, i.number as number, i.title as title
		from TrackSyllabusItem i join i.syllabus s
		where s.track.id in :trackIds and i.uid in :uids
		order by s.id
		""")
	List<SyllabusTitle> findTitles(
		@Param("trackIds") Collection<Integer> trackIds,
		@Param("uids") Collection<String> uids);

	/** Temas de la última versión del temario, con las preguntas ya aprobadas de cada uno. */
	@Query("""
		select new es.jualas.oposicionesjava.dto.TrackTopicOut(i.uid, i.block, i.number, i.title,
			(select count(q) from Question q
			where q.track.id = :trackId and q.syllabusUid = i.uid and q.pendingReview = false))
		from TrackSyllabusItem i
		where i.syllabus.id = (select max(s.id) from TrackSyllabus s where s.track.id = :trackId)
		order by i.sortOrder, i.id
		""")
	List<TrackTopicOut> findCurrentTopics(@Param("trackId") Integer trackId);

	@Query("""
		select count(i) > 0 from TrackSyllabusItem i
		where i.uid = :uid
		and i.syllabus.id = (select max(s.id) from TrackSyllabus s where s.track.id = :trackId)
		""")
	boolean existsCurrentTopic(@Param("trackId") Integer trackId, @Param("uid") String uid);

	interface SyllabusTitle {

		Integer getTrackId();

		String getUid();

		String getBlock();

		Integer getNumber();

		String getTitle();
	}
}
