package es.jualas.oposicionesjava.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import es.jualas.oposicionesjava.domain.AdministrationLevel;
import es.jualas.oposicionesjava.domain.Convocatoria;
import es.jualas.oposicionesjava.domain.ConvocatoriaMilestone;
import es.jualas.oposicionesjava.domain.ConvocatoriaPhase;
import es.jualas.oposicionesjava.domain.ConvocatoriaTurn;
import es.jualas.oposicionesjava.domain.ExamTrack;
import es.jualas.oposicionesjava.domain.MilestoneKind;
import es.jualas.oposicionesjava.domain.TrackSyllabus;
import es.jualas.oposicionesjava.domain.TrackSyllabusItem;
import es.jualas.oposicionesjava.dto.ConvocatoriaOut;
import es.jualas.oposicionesjava.dto.TrackSyllabusDiffOut;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ConvocatoriaServiceTest {

	@Test
	void acceptsValidHttpAndHttpsUrlsAndRejectsUnsafeSchemes() {
		ConvocatoriaService.validateOptionalHttpUrl(null, "boe_url");
		ConvocatoriaService.validateOptionalHttpUrl("https://www.boe.es/diario_boe/txt.php?id=BOE-A-2026-1", "boe_url");
		ConvocatoriaService.validateOptionalHttpUrl("http://example.org/sede", "portal_url");

		assertThatThrownBy(() -> ConvocatoriaService.validateOptionalHttpUrl("javascript:alert(1)", "boe_url"))
			.isInstanceOf(InvalidConvocatoriaDataException.class);
		assertThatThrownBy(() -> ConvocatoriaService.validateOptionalHttpUrl("file:///etc/passwd", "portal_url"))
			.isInstanceOf(InvalidConvocatoriaDataException.class);
		assertThatThrownBy(() -> ConvocatoriaService.validateOptionalHttpUrl("not a url", "boe_url"))
			.isInstanceOf(InvalidConvocatoriaDataException.class);
	}

	@Test
	void rejectsEndDateBeforeStartDate() {
		ConvocatoriaService.validateDateRange(LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 20));
		ConvocatoriaService.validateDateRange(LocalDate.of(2026, 5, 1), LocalDate.of(2026, 5, 1));
		ConvocatoriaService.validateDateRange(null, LocalDate.of(2026, 5, 20));

		assertThatThrownBy(() -> ConvocatoriaService.validateDateRange(
			LocalDate.of(2026, 5, 20), LocalDate.of(2026, 5, 1)))
			.isInstanceOf(InvalidConvocatoriaDataException.class);
	}

	@Test
	void sanitizeChecklistTrimsAndEnforcesLimits() {
		Map<String, Boolean> raw = new LinkedHashMap<>();
		raw.put(" tasas_pagadas ", true);
		raw.put("titulo_compulsado", null);

		Map<String, Boolean> clean = UserConvocatoriaService.sanitizeChecklist(raw);
		assertThat(clean).containsEntry("tasas_pagadas", true).containsEntry("titulo_compulsado", false);

		assertThatThrownBy(() -> UserConvocatoriaService.sanitizeChecklist(Map.of("   ", true)))
			.isInstanceOf(InvalidConvocatoriaDataException.class);

		Map<String, Boolean> tooMany = new LinkedHashMap<>();
		for (int i = 0; i < 51; i++) {
			tooMany.put("k" + i, true);
		}
		assertThatThrownBy(() -> UserConvocatoriaService.sanitizeChecklist(tooMany))
			.isInstanceOf(InvalidConvocatoriaDataException.class);
	}

	@Test
	void nextCriticalMilestoneSelectsEarliestUpcomingCriticalDate() {
		ExamTrack track = ExamTrack.create("tai-demo", "TAI Demo", AdministrationLevel.estatal, true, null);
		Convocatoria c = Convocatoria.create(
			track, "tai-2026", "TAI 2026", 2026, ConvocatoriaTurn.libre, 100,
			null, null, null, ConvocatoriaPhase.instancias_abiertas, true);

		ConvocatoriaMilestone past = ConvocatoriaMilestone.create(
			c, MilestoneKind.fin_instancias, "Pasado", LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 15),
			true, null, null, 1);
		ConvocatoriaMilestone nonCritical = ConvocatoriaMilestone.create(
			c, MilestoneKind.publicacion_boe, "Informativo", LocalDate.of(2026, 3, 2), null,
			false, null, null, 2);
		ConvocatoriaMilestone exam = ConvocatoriaMilestone.create(
			c, MilestoneKind.fecha_examen, "Examen", LocalDate.of(2026, 9, 20), null,
			true, null, null, 4);
		ConvocatoriaMilestone subsanacion = ConvocatoriaMilestone.create(
			c, MilestoneKind.fin_subsanacion, "Fin subsanación", LocalDate.of(2026, 4, 1), LocalDate.of(2026, 4, 15),
			true, null, null, 3);

		ConvocatoriaOut out = ConvocatoriaOut.from(
			c, List.of(past, nonCritical, exam, subsanacion), LocalDate.of(2026, 3, 1));
		assertThat(out.nextCriticalMilestone()).isNotNull();
		assertThat(out.nextCriticalMilestone().title()).isEqualTo("Fin subsanación");
	}

	@Test
	void computesSyllabusDiffAcrossVersions() {
		ExamTrack track = ExamTrack.create("tai-demo", "TAI Demo", AdministrationLevel.estatal, true, null);
		TrackSyllabus v2025 = TrackSyllabus.create(track, "pkg-2025", "2025.1", "Temario 2025");
		TrackSyllabus v2026 = TrackSyllabus.create(track, "pkg-2026", "2026.1", "Temario 2026");

		List<TrackSyllabusItem> prev = List.of(
			TrackSyllabusItem.create(v2025, "t-1", "I", 1, "Constitución Española", 1),
			TrackSyllabusItem.create(v2025, "t-2", "I", 2, "Organización antigua", 2),
			TrackSyllabusItem.create(v2025, "t-3", "I", 3, "Tema suprimido", 3));
		List<TrackSyllabusItem> curr = List.of(
			TrackSyllabusItem.create(v2026, "t-1", "I", 1, "Constitución Española", 1),
			TrackSyllabusItem.create(v2026, "t-2", "I", 2, "Organización actualizada", 2),
			TrackSyllabusItem.create(v2026, "t-4", "I", 3, "Tema nuevo IA", 3));

		TrackSyllabusDiffOut diff = TrackTopicService.computeDiff(1, "2025.1", "2026.1", prev, curr);
		assertThat(diff.hasChanges()).isTrue();
		assertThat(diff.added()).extracting(i -> i.uid()).containsExactly("t-4");
		assertThat(diff.removed()).extracting(i -> i.uid()).containsExactly("t-3");
		assertThat(diff.modified()).hasSize(1);
		assertThat(diff.modified().getFirst().previousTitle()).isEqualTo("Organización antigua");
		assertThat(diff.modified().getFirst().title()).isEqualTo("Organización actualizada");
	}
}
