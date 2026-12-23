package es.jualas.oposicionesjava.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class ApiTokenRateLimiter {

	static final int MAX_CREATES = 20;
	static final Duration WINDOW = Duration.ofMinutes(15);

	private final Clock clock;
	private final ConcurrentHashMap<String, Deque<Instant>> creates = new ConcurrentHashMap<>();

	public ApiTokenRateLimiter() {
		this(Clock.systemUTC());
	}

	ApiTokenRateLimiter(Clock clock) {
		this.clock = clock;
	}

	public void checkAndRecordCreate(Integer userId) {
		String key = "u:" + (userId == null ? "unknown" : userId);
		Instant now = clock.instant();
		Deque<Instant> window = creates.computeIfAbsent(key, ignored -> new ArrayDeque<>());
		synchronized (window) {
			prune(window, now);
			if (window.size() >= MAX_CREATES) {
				throw new TooManyApiTokenRequestsException();
			}
			window.addLast(now);
		}
	}

	private static void prune(Deque<Instant> window, Instant now) {
		Instant cutoff = now.minus(WINDOW);
		while (!window.isEmpty() && window.peekFirst().isBefore(cutoff)) {
			window.removeFirst();
		}
	}
}
