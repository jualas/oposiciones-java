package es.jualas.oposicionesjava.service;

import es.jualas.oposicionesjava.dto.HealthResponse;
import org.springframework.stereotype.Service;

@Service
public class HealthService {

	public HealthResponse status() {
		return new HealthResponse("ok");
	}
}
