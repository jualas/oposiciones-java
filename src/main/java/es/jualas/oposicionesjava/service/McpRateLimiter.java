package es.jualas.oposicionesjava.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class McpRateLimiter {

	static final int MAX_CALLS = 120;
	static final Duration WINDOW = Duration.ofMinutes(1);

	private final Clock clock;
	private final ConcurrentHashMap<Integer, Deque<Instant>> calls = new ConcurrentHashMap<>();

	public McpRateLimiter() {
		this(Clock.systemUTC());
	}

	McpRateLimiter(Clock clock) {
		this.clock = clock;
	}

	public void checkAndRecord(Integer userId) {
		if (userId == null) {
			throw new McpRateLimitedException();
		}
		Instant now = clock.instant();
		Deque<Instant> window = calls.computeIfAbsent(userId, ignored -> new ArrayDeque<>());
		synchronized (window) {
			Instant cutoff = now.minus(WINDOW);
			while (!window.isEmpty() && window.peekFirst().isBefore(cutoff)) {
				window.removeFirst();
			}
			if (window.size() >= MAX_CALLS) {
				throw new McpRateLimitedException();
			}
			window.addLast(now);
		}
	}
}
