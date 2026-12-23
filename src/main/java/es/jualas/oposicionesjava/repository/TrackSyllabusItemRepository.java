package es.jualas.oposicionesjava.repository;

import es.jualas.oposicionesjava.domain.TrackSyllabusItem;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TrackSyllabusItemRepository extends JpaRepository<TrackSyllabusItem, Integer> {

	Optional<TrackSyllabusItem> findBySyllabus_IdAndUid(Integer syllabusId, String uid);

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

	interface SyllabusTitle {

		Integer getTrackId();

		String getUid();

		String getBlock();

		Integer getNumber();

		String getTitle();
	}
}
