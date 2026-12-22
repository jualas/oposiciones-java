package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.AdministrationLevel;
import es.jualas.oposicionesjava.domain.ExamTrack;
import es.jualas.oposicionesjava.dto.CuerpoCatalogItemOut;
import es.jualas.oposicionesjava.dto.CuerpoCatalogOut;
import es.jualas.oposicionesjava.dto.CuerpoPrepararOut;
import es.jualas.oposicionesjava.dto.ExamTrackOut;
import es.jualas.oposicionesjava.repository.ExamTrackRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CuerpoCatalogService {

	private static final Pattern CUERPO_ID = Pattern.compile("^[a-z0-9][a-z0-9-]{0,139}$");

	private final UserRepository users;
	private final ExamTrackRepository tracks;
	private final CuerpoCatalog catalog;

	public CuerpoCatalogService(UserRepository users, ExamTrackRepository tracks, CuerpoCatalog catalog) {
		this.users = users;
		this.tracks = tracks;
		this.catalog = catalog;
	}

	@Transactional(readOnly = true)
	public CuerpoCatalogOut list(Integer adminId, String q, String familia, String grupo) {
		AdminAccess.requireAdmin(users, adminId);
		CuerpoCatalog.CatalogDocument document = catalog.load();
		Map<String, ExamTrack> bySlug = new LinkedHashMap<>();
		for (ExamTrack track : tracks.findAllByOrderByTitleAsc()) {
			bySlug.put(track.getSlug(), track);
		}
		List<CuerpoCatalogItemOut> items = new ArrayList<>();
		for (CuerpoCatalog.CuerpoFicha ficha : document.cuerpos()) {
			if (!matches(ficha, q, familia, grupo)) {
				continue;
			}
			ExamTrack track = bySlug.get(ficha.slug());
			items.add(toItem(ficha, track));
		}
		return new CuerpoCatalogOut(
			document.consultado(),
			document.alcance(),
			document.fueraDeEsteCatalogo(),
			document.accesoComun(),
			items.size(),
			items);
	}

	@Transactional
	public CuerpoPrepararOut preparar(Integer adminId, String cuerpoId) {
		AdminAccess.requireAdmin(users, adminId);
		CuerpoCatalog.CuerpoFicha ficha = find(cuerpoId);
		if (!ficha.preparable()) {
			String note = ficha.nota();
			throw new CuerpoNotPreparableException(
				note == null || note.isBlank()
					? "Este cuerpo no se puede añadir como un solo itinerario"
					: note);
		}
		String slug = ficha.slug().length() > 120 ? ficha.slug().substring(0, 120) : ficha.slug();
		return tracks.findBySlug(slug)
			.map(existing -> new CuerpoPrepararOut(false, ExamTrackOut.from(existing)))
			.orElseGet(() -> createTrack(ficha, slug));
	}

	private CuerpoPrepararOut createTrack(CuerpoCatalog.CuerpoFicha ficha, String slug) {
		String nivel = ficha.nivel();
		AdministrationLevel level = AdministrationLevel.estatal;
		if ("autonomica".equals(nivel) || "local".equals(nivel) || "estatal".equals(nivel)) {
			level = AdministrationLevel.valueOf(nivel);
		}
		String title = ficha.nombre().length() > 300 ? ficha.nombre().substring(0, 300) : ficha.nombre();
		Map<String, Object> metadata = new LinkedHashMap<>();
		metadata.put("cuerpo_id", ficha.id());
		metadata.put("codigo", ficha.codigo());
		metadata.put("grupo", ficha.grupo());
		metadata.put("familia", ficha.familia());
		metadata.put("organo", ficha.organo());
		metadata.put("titulacion", ficha.titulacion());
		metadata.put("acceso", ficha.acceso());
		metadata.put("enlace", ficha.enlace());
		metadata.put("nota", ficha.nota());
		metadata.put("origen", "catalogo_cuerpos");
		try {
			ExamTrack saved = tracks.save(ExamTrack.create(slug, title, level, false, metadata));
			return new CuerpoPrepararOut(true, ExamTrackOut.from(saved));
		}
		catch (DataIntegrityViolationException ex) {
			ExamTrack existing = tracks.findBySlug(slug).orElseThrow(() -> ex);
			return new CuerpoPrepararOut(false, ExamTrackOut.from(existing));
		}
	}

	private CuerpoCatalog.CuerpoFicha find(String cuerpoId) {
		if (cuerpoId == null || !CUERPO_ID.matcher(cuerpoId).matches()) {
			throw new CuerpoNotFoundException();
		}
		for (CuerpoCatalog.CuerpoFicha ficha : catalog.load().cuerpos()) {
			if (cuerpoId.equals(ficha.id())) {
				return ficha;
			}
		}
		throw new CuerpoNotFoundException();
	}

	private static boolean matches(CuerpoCatalog.CuerpoFicha ficha, String q, String familia, String grupo) {
		if (familia != null && !familia.isBlank() && !familia.equals(ficha.familia())) {
			return false;
		}
		if (grupo != null && !grupo.isBlank() && !grupo.equals(ficha.grupo() == null ? "" : ficha.grupo())) {
			return false;
		}
		if (q == null || q.isBlank()) {
			return true;
		}
		String needle = q.strip().toLowerCase(Locale.ROOT);
		String blob = String.join(" ",
			nullToEmpty(ficha.nombre()),
			nullToEmpty(ficha.codigo()),
			nullToEmpty(ficha.organo()),
			nullToEmpty(ficha.sector()),
			nullToEmpty(ficha.titulacion()),
			nullToEmpty(ficha.acceso())).toLowerCase(Locale.ROOT);
		return blob.contains(needle);
	}

	private static CuerpoCatalogItemOut toItem(CuerpoCatalog.CuerpoFicha ficha, ExamTrack track) {
		return new CuerpoCatalogItemOut(
			ficha.id(),
			ficha.slug(),
			ficha.nombre(),
			ficha.familia(),
			ficha.grupo(),
			ficha.codigo(),
			ficha.organo(),
			ficha.sector(),
			ficha.nivel(),
			ficha.titulacion(),
			ficha.acceso(),
			ficha.enlace(),
			ficha.fuentes(),
			ficha.nota(),
			ficha.preparable(),
			track == null ? null : track.getId(),
			track == null ? null : track.isPublished());
	}

	private static String nullToEmpty(String value) {
		return value == null ? "" : value;
	}
}
