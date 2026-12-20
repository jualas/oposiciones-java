package es.jualas.oposicionesjava.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DashboardServiceTest {

	@Test
	void accuracyRoundsToFourDecimalsAndZeroWhenEmpty() {
		assertThat(DashboardService.accuracy(0, 0)).isEqualTo(0.0);
		assertThat(DashboardService.accuracy(1, 3)).isEqualTo(0.3333);
		assertThat(DashboardService.accuracy(2, 2)).isEqualTo(1.0);
	}
}
