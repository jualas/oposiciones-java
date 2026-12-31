package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.Convocatoria;
import es.jualas.oposicionesjava.domain.ConvocatoriaMilestone;
import es.jualas.oposicionesjava.domain.ExamTrack;
import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.dto.ConvocatoriaCreate;
import es.jualas.oposicionesjava.dto.ConvocatoriaMilestoneCreate;
import es.jualas.oposicionesjava.dto.ConvocatoriaMilestoneOut;
import es.jualas.oposicionesjava.dto.ConvocatoriaMilestoneUpdate;
import es.jualas.oposicionesjava.dto.ConvocatoriaOut;
import es.jualas.oposicionesjava.dto.ConvocatoriaUpdate;
import es.jualas.oposicionesjava.repository.ConvocatoriaMilestoneRepository;
import es.jualas.oposicionesjava.repository.ConvocatoriaRepository;
import es.jualas.oposicionesjava.repository.ExamTrackRepository;
import es.jualas.oposicionesjava.repository.UserConvocatoriaRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.net.URI;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConvocatoriaService {

	private final UserRepository users;
	private final ExamTrackRepository tracks;
	private final ConvocatoriaRepository convocatorias;
	private final ConvocatoriaMilestoneRepository milestones;
	private final UserConvocatoriaRepository followers;

	public ConvocatoriaService(
			UserRepository users,
			ExamTrackRepository tracks,
			ConvocatoriaRepository convocatorias,
			ConvocatoriaMilestoneRepository milestones,
			UserConvocatoriaRepository followers) {
		this.users = users;
		this.tracks = tracks;
		this.convocatorias = convocatorias;
		this.milestones = milestones;
		this.followers = followers;
	}

	@Transactional(readOnly = true)
	public List<ConvocatoriaOut> listCatalog(
			Integer userId,
			UserRole activeRole,
			Integer trackId,
			boolean includeUnpublished) {
		requireActiveUser(userId);
		boolean allowUnpublished = includeUnpublished && activeRole == UserRole.administrador;
		List<Convocatoria> items = convocatorias.findCatalog(trackId, allowUnpublished);
		return toOutputs(items, LocalDate.now());
	}

	@Transactional(readOnly = true)
	public ConvocatoriaOut getDetail(Integer userId, UserRole activeRole, Integer convocatoriaId) {
		requireActiveUser(userId);
		Convocatoria c = convocatorias.findByIdFetched(convocatoriaId)
			.orElseThrow(ConvocatoriaNotFoundException::new);
		boolean isAdminView = activeRole == UserRole.administrador;
		if (!isAdminView && (!c.isPublished() || !c.getTrack().isPublished())) {
			throw new ConvocatoriaNotFoundException();
		}
		List<ConvocatoriaMilestone> list = milestones.findByConvocatoriaIdOrdered(c.getId());
		return ConvocatoriaOut.from(c, list, LocalDate.now());
	}

	@Transactional
	public ConvocatoriaOut create(Integer adminId, ConvocatoriaCreate body) {
		AdminAccess.requireAdmin(users, adminId);
		ExamTrack track = tracks.findById(body.trackId()).orElseThrow(TrackMissingException::new);
		if (convocatorias.existsByCode(body.code())) {
			throw new ConvocatoriaCodeAlreadyExistsException();
		}
		validateOptionalHttpUrl(body.boeUrl(), "boe_url");
		validateOptionalHttpUrl(body.portalUrl(), "portal_url");
		try {
			Convocatoria saved = convocatorias.saveAndFlush(Convocatoria.create(
				track,
				body.code(),
				body.title(),
				body.year(),
				body.turn(),
				body.seats(),
				body.boeId(),
				body.boeUrl(),
				body.portalUrl(),
				body.phase(),
				Boolean.TRUE.equals(body.published())));
			return ConvocatoriaOut.from(saved, List.of(), LocalDate.now());
		}
		catch (DataIntegrityViolationException ex) {
			throw new ConvocatoriaCodeAlreadyExistsException();
		}
	}

	@Transactional
	public ConvocatoriaOut update(Integer adminId, Integer convocatoriaId, ConvocatoriaUpdate body) {
		AdminAccess.requireAdmin(users, adminId);
		Convocatoria c = convocatorias.findByIdFetched(convocatoriaId)
			.orElseThrow(ConvocatoriaNotFoundException::new);
		if (body.title() != null) {
			if (body.title().isEmpty()) {
				throw new InvalidConvocatoriaDataException("El título no puede quedar vacío");
			}
			c.setTitle(body.title());
		}
		if (body.year() != null) {
			c.setYear(body.year());
		}
		if (body.turn() != null) {
			c.setTurn(body.turn());
		}
		if (body.seats() != null) {
			c.setSeats(body.seats());
		}
		if (body.boeId() != null) {
			c.setBoeId(body.boeId().isEmpty() ? null : body.boeId());
		}
		if (body.boeUrl() != null) {
			String normalized = body.boeUrl().isEmpty() ? null : body.boeUrl();
			validateOptionalHttpUrl(normalized, "boe_url");
			c.setBoeUrl(normalized);
		}
		if (body.portalUrl() != null) {
			String normalized = body.portalUrl().isEmpty() ? null : body.portalUrl();
			validateOptionalHttpUrl(normalized, "portal_url");
			c.setPortalUrl(normalized);
		}
		if (body.phase() != null) {
			c.setPhase(body.phase());
		}
		if (body.published() != null) {
			c.setPublished(body.published());
		}
		c.touch();
		List<ConvocatoriaMilestone> list = milestones.findByConvocatoriaIdOrdered(c.getId());
		return ConvocatoriaOut.from(c, list, LocalDate.now());
	}

	@Transactional
	public void delete(Integer adminId, Integer convocatoriaId) {
		AdminAccess.requireAdmin(users, adminId);
		Convocatoria c = convocatorias.findByIdForUpdate(convocatoriaId)
			.orElseThrow(ConvocatoriaNotFoundException::new);
		if (followers.existsByConvocatoriaId(c.getId()) || users.existsByConvocatoriaId(c.getCode())) {
			throw new ConvocatoriaInUseException();
		}
		convocatorias.delete(c);
	}

	@Transactional
	public ConvocatoriaMilestoneOut addMilestone(
			Integer adminId,
			Integer convocatoriaId,
			ConvocatoriaMilestoneCreate body) {
		AdminAccess.requireAdmin(users, adminId);
		Convocatoria c = convocatorias.findById(convocatoriaId)
			.orElseThrow(ConvocatoriaNotFoundException::new);
		validateDateRange(body.startsAt(), body.endsAt());
		validateOptionalHttpUrl(body.officialUrl(), "official_url");
		ConvocatoriaMilestone saved = milestones.save(ConvocatoriaMilestone.create(
			c,
			body.kind(),
			body.title(),
			body.startsAt(),
			body.endsAt(),
			Boolean.TRUE.equals(body.critical()),
			body.officialUrl(),
			body.notes(),
			body.sortOrder() == null ? 0 : body.sortOrder()));
		c.touch();
		return ConvocatoriaMilestoneOut.from(saved);
	}

	@Transactional
	public ConvocatoriaMilestoneOut updateMilestone(
			Integer adminId,
			Integer convocatoriaId,
			Integer milestoneId,
			ConvocatoriaMilestoneUpdate body) {
		AdminAccess.requireAdmin(users, adminId);
		ConvocatoriaMilestone m = milestones.findByIdAndConvocatoriaId(milestoneId, convocatoriaId)
			.orElseThrow(ConvocatoriaMilestoneNotFoundException::new);
		LocalDate nextStart = body.startsAt() != null ? body.startsAt() : m.getStartsAt();
		LocalDate nextEnd = body.endsAt() != null ? body.endsAt() : m.getEndsAt();
		validateDateRange(nextStart, nextEnd);
		if (body.kind() != null) {
			m.setKind(body.kind());
		}
		if (body.title() != null) {
			if (body.title().isEmpty()) {
				throw new InvalidConvocatoriaDataException("El título del hito no puede quedar vacío");
			}
			m.setTitle(body.title());
		}
		if (body.startsAt() != null) {
			m.setStartsAt(body.startsAt());
		}
		if (body.endsAt() != null) {
			m.setEndsAt(body.endsAt());
		}
		if (body.critical() != null) {
			m.setCritical(body.critical());
		}
		if (body.officialUrl() != null) {
			String normalized = body.officialUrl().isEmpty() ? null : body.officialUrl();
			validateOptionalHttpUrl(normalized, "official_url");
			m.setOfficialUrl(normalized);
		}
		if (body.notes() != null) {
			m.setNotes(body.notes().isEmpty() ? null : body.notes());
		}
		if (body.sortOrder() != null) {
			m.setSortOrder(body.sortOrder());
		}
		m.getConvocatoria().touch();
		return ConvocatoriaMilestoneOut.from(m);
	}

	@Transactional
	public void deleteMilestone(Integer adminId, Integer convocatoriaId, Integer milestoneId) {
		AdminAccess.requireAdmin(users, adminId);
		ConvocatoriaMilestone m = milestones.findByIdAndConvocatoriaId(milestoneId, convocatoriaId)
			.orElseThrow(ConvocatoriaMilestoneNotFoundException::new);
		m.getConvocatoria().touch();
		milestones.delete(m);
	}

	List<ConvocatoriaOut> toOutputs(List<Convocatoria> items, LocalDate today) {
		if (items.isEmpty()) {
			return List.of();
		}
		Map<Integer, List<ConvocatoriaMilestone>> byConvocatoria = groupMilestones(items);
		List<ConvocatoriaOut> result = new ArrayList<>(items.size());
		for (Convocatoria c : items) {
			result.add(ConvocatoriaOut.from(c, byConvocatoria.getOrDefault(c.getId(), List.of()), today));
		}
		return result;
	}

	Map<Integer, List<ConvocatoriaMilestone>> groupMilestones(List<Convocatoria> items) {
		Map<Integer, List<ConvocatoriaMilestone>> grouped = new LinkedHashMap<>();
		if (items.isEmpty()) {
			return grouped;
		}
		List<Integer> ids = items.stream().map(Convocatoria::getId).distinct().toList();
		for (ConvocatoriaMilestone m : milestones.findByConvocatoriaIdsOrdered(ids)) {
			grouped.computeIfAbsent(m.getConvocatoria().getId(), ignored -> new ArrayList<>()).add(m);
		}
		return grouped;
	}

	private void requireActiveUser(Integer userId) {
		var user = users.findById(userId).orElseThrow(UserNotValidException::new);
		if (!user.isActive()) {
			throw new UserNotValidException();
		}
	}

	static void validateDateRange(LocalDate startsAt, LocalDate endsAt) {
		if (startsAt != null && endsAt != null && endsAt.isBefore(startsAt)) {
			throw new InvalidConvocatoriaDataException("La fecha de fin no puede ser anterior a la fecha de inicio");
		}
	}

	static void validateOptionalHttpUrl(String rawUrl, String field) {
		if (rawUrl == null || rawUrl.isBlank()) {
			return;
		}
		try {
			URI uri = URI.create(rawUrl);
			String scheme = uri.getScheme();
			if (scheme == null || uri.getHost() == null || uri.getHost().isBlank()) {
				throw new InvalidConvocatoriaDataException(field + ": debe ser una URL http o https válida");
			}
			String lower = scheme.toLowerCase(Locale.ROOT);
			if (!"http".equals(lower) && !"https".equals(lower)) {
				throw new InvalidConvocatoriaDataException(field + ": solo se admiten URLs http o https");
			}
		}
		catch (IllegalArgumentException ex) {
			throw new InvalidConvocatoriaDataException(field + ": formato de URL no válido");
		}
	}
}
