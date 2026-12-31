package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.domain.Convocatoria;
import es.jualas.oposicionesjava.domain.ConvocatoriaMilestone;
import es.jualas.oposicionesjava.domain.User;
import es.jualas.oposicionesjava.domain.UserConvocatoria;
import es.jualas.oposicionesjava.domain.UserConvocatoriaEvent;
import es.jualas.oposicionesjava.domain.UserRole;
import es.jualas.oposicionesjava.dto.UserConvocatoriaCreate;
import es.jualas.oposicionesjava.dto.UserConvocatoriaOut;
import es.jualas.oposicionesjava.dto.UserConvocatoriaUpdate;
import es.jualas.oposicionesjava.repository.ConvocatoriaMilestoneRepository;
import es.jualas.oposicionesjava.repository.ConvocatoriaRepository;
import es.jualas.oposicionesjava.repository.UserConvocatoriaEventRepository;
import es.jualas.oposicionesjava.repository.UserConvocatoriaRepository;
import es.jualas.oposicionesjava.repository.UserRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserConvocatoriaService {

	private static final int MAX_CHECKLIST_ENTRIES = 50;
	private static final int MAX_CHECKLIST_KEY_LENGTH = 80;

	private final UserRepository users;
	private final ConvocatoriaRepository convocatorias;
	private final ConvocatoriaMilestoneRepository milestones;
	private final UserConvocatoriaRepository userConvocatorias;
	private final UserConvocatoriaEventRepository convocatoriaEvents;

	public UserConvocatoriaService(
			UserRepository users,
			ConvocatoriaRepository convocatorias,
			ConvocatoriaMilestoneRepository milestones,
			UserConvocatoriaRepository userConvocatorias,
			UserConvocatoriaEventRepository convocatoriaEvents) {
		this.users = users;
		this.convocatorias = convocatorias;
		this.milestones = milestones;
		this.userConvocatorias = userConvocatorias;
		this.convocatoriaEvents = convocatoriaEvents;
	}

	@Transactional(readOnly = true)
	public List<UserConvocatoriaOut> listMine(Integer userId, UserRole activeRole) {
		User user = requireOpositorAccess(userId, activeRole);
		List<UserConvocatoria> items = userConvocatorias.findByUserIdFetched(user.getId());
		if (items.isEmpty()) {
			return List.of();
		}
		List<Integer> convIds = items.stream()
			.map(uc -> uc.getConvocatoria().getId())
			.distinct()
			.toList();
		Map<Integer, List<ConvocatoriaMilestone>> byConv = new LinkedHashMap<>();
		for (ConvocatoriaMilestone m : milestones.findByConvocatoriaIdsOrdered(convIds)) {
			byConv.computeIfAbsent(m.getConvocatoria().getId(), ignored -> new ArrayList<>()).add(m);
		}
		LocalDate today = LocalDate.now();
		return items.stream()
			.map(uc -> UserConvocatoriaOut.from(
				uc,
				byConv.getOrDefault(uc.getConvocatoria().getId(), List.of()),
				today))
			.toList();
	}

	@Transactional
	public UserConvocatoriaOut track(Integer userId, UserRole activeRole, UserConvocatoriaCreate body) {
		User user = requireOpositorAccess(userId, activeRole);
		Convocatoria c = convocatorias.findByIdFetched(body.convocatoriaId())
			.orElseThrow(ConvocatoriaNotFoundException::new);
		if (!c.isPublished() || !c.getTrack().isPublished()) {
			throw new ConvocatoriaNotFoundException();
		}
		if (userConvocatorias.existsByUserIdAndConvocatoriaId(user.getId(), c.getId())) {
			throw new UserConvocatoriaAlreadyExistsException();
		}
		Map<String, Boolean> checklist = sanitizeChecklist(body.checklist());
		var existingPrimary = userConvocatorias.findPrimaryByUserId(user.getId());
		boolean makePrimary = Boolean.TRUE.equals(body.primary()) || existingPrimary.isEmpty();
		if (makePrimary && existingPrimary.isPresent()) {
			existingPrimary.get().setPrimary(false);
			existingPrimary.get().touch();
			userConvocatorias.flush();
		}
		try {
			UserConvocatoria saved = userConvocatorias.saveAndFlush(UserConvocatoria.create(
				user,
				c,
				makePrimary,
				body.stage(),
				body.registrationRef(),
				checklist,
				body.personalNotes()));
			if (makePrimary) {
				syncPrimaryConvocatoriaCode(user, c.getCode());
			}
			List<ConvocatoriaMilestone> ms = milestones.findByConvocatoriaIdOrdered(c.getId());
			return UserConvocatoriaOut.from(saved, ms, LocalDate.now());
		}
		catch (DataIntegrityViolationException ex) {
			throw new UserConvocatoriaAlreadyExistsException();
		}
	}

	@Transactional
	public UserConvocatoriaOut update(
			Integer userId,
			UserRole activeRole,
			Integer trackingId,
			UserConvocatoriaUpdate body) {
		User user = requireOpositorAccess(userId, activeRole);
		UserConvocatoria uc = userConvocatorias.findByIdAndUserIdFetched(trackingId, user.getId())
			.orElseThrow(UserConvocatoriaNotFoundException::new);
		if (body.stage() != null) {
			uc.setStage(body.stage());
		}
		if (body.registrationRef() != null) {
			uc.setRegistrationRef(body.registrationRef().isEmpty() ? null : body.registrationRef());
		}
		if (body.checklist() != null) {
			uc.setChecklist(sanitizeChecklist(body.checklist()));
		}
		if (body.personalNotes() != null) {
			uc.setPersonalNotes(body.personalNotes().isEmpty() ? null : body.personalNotes());
		}
		if (Boolean.TRUE.equals(body.primary()) && !uc.isPrimary()) {
			userConvocatorias.findPrimaryByUserId(user.getId()).ifPresent(prev -> {
				if (!prev.getId().equals(uc.getId())) {
					prev.setPrimary(false);
					prev.touch();
					userConvocatorias.flush();
				}
			});
			uc.setPrimary(true);
			syncPrimaryConvocatoriaCode(user, uc.getConvocatoria().getCode());
		}
		uc.touch();
		userConvocatorias.flush();
		List<ConvocatoriaMilestone> ms = milestones.findByConvocatoriaIdOrdered(uc.getConvocatoria().getId());
		return UserConvocatoriaOut.from(uc, ms, LocalDate.now());
	}

	@Transactional
	public void untrack(Integer userId, UserRole activeRole, Integer trackingId) {
		User user = requireOpositorAccess(userId, activeRole);
		UserConvocatoria uc = userConvocatorias.findByIdAndUserIdFetched(trackingId, user.getId())
			.orElseThrow(UserConvocatoriaNotFoundException::new);
		boolean wasPrimary = uc.isPrimary();
		userConvocatorias.delete(uc);
		userConvocatorias.flush();
		if (wasPrimary) {
			List<UserConvocatoria> remaining = userConvocatorias.findByUserIdFetched(user.getId());
			if (!remaining.isEmpty()) {
				UserConvocatoria nextPrimary = remaining.getFirst();
				nextPrimary.setPrimary(true);
				nextPrimary.touch();
				userConvocatorias.flush();
				syncPrimaryConvocatoriaCode(user, nextPrimary.getConvocatoria().getCode());
			}
			else {
				syncPrimaryConvocatoriaCode(user, null);
			}
		}
	}

	private void syncPrimaryConvocatoriaCode(User user, String code) {
		String previous = user.getConvocatoriaId();
		if (user.applyConvocatoria(code)) {
			convocatoriaEvents.save(UserConvocatoriaEvent.record(user, previous, code, "convocatoria_primary"));
		}
	}

	private User requireOpositorAccess(Integer userId, UserRole activeRole) {
		User user = users.findById(userId).orElseThrow(UserNotValidException::new);
		if (!user.isActive()) {
			throw new UserNotValidException();
		}
		boolean actingAsOpositor = user.isOpositor()
			|| (user.getRole() == UserRole.administrador && activeRole == UserRole.opositor);
		if (!actingAsOpositor) {
			throw new NotOpositorException("Solo opositores gestionan su seguimiento de convocatorias");
		}
		return user;
	}

	static Map<String, Boolean> sanitizeChecklist(Map<String, Boolean> raw) {
		if (raw == null || raw.isEmpty()) {
			return new LinkedHashMap<>();
		}
		if (raw.size() > MAX_CHECKLIST_ENTRIES) {
			throw new InvalidConvocatoriaDataException(
				"El checklist no puede superar " + MAX_CHECKLIST_ENTRIES + " elementos");
		}
		Map<String, Boolean> clean = new LinkedHashMap<>();
		for (Map.Entry<String, Boolean> entry : raw.entrySet()) {
			String key = entry.getKey() == null ? "" : entry.getKey().strip();
			if (key.isEmpty() || key.length() > MAX_CHECKLIST_KEY_LENGTH) {
				throw new InvalidConvocatoriaDataException(
					"Cada clave del checklist debe tener entre 1 y " + MAX_CHECKLIST_KEY_LENGTH + " caracteres");
			}
			clean.put(key, Boolean.TRUE.equals(entry.getValue()));
		}
		return clean;
	}
}
