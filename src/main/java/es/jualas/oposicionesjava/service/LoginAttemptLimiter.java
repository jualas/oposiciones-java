package es.jualas.oposicionesjava.service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class LoginAttemptLimiter {

	static final int MAX_ATTEMPTS = 10;
	static final Duration WINDOW = Duration.ofMinutes(15);

	private final Clock clock;
	private final ConcurrentHashMap<String, Deque<Instant>> attempts = new ConcurrentHashMap<>();

	public LoginAttemptLimiter() {
		this(Clock.systemUTC());
	}

	LoginAttemptLimiter(Clock clock) {
		this.clock = clock;
	}

	public void check(String clientKey) {
		String key = key(clientKey);
		Instant now = clock.instant();
		Deque<Instant> window = attempts.computeIfAbsent(key, ignored -> new ArrayDeque<>());
		synchronized (window) {
			prune(window, now);
			if (window.size() >= MAX_ATTEMPTS) {
				throw new TooManyLoginAttemptsException();
			}
		}
	}

	public void recordFailure(String clientKey) {
		String key = key(clientKey);
		Instant now = clock.instant();
		Deque<Instant> window = attempts.computeIfAbsent(key, ignored -> new ArrayDeque<>());
		synchronized (window) {
			prune(window, now);
			window.addLast(now);
		}
	}

	public void reset(String clientKey) {
		attempts.remove(key(clientKey));
	}

	private static String key(String clientKey) {
		return clientKey == null || clientKey.isBlank() ? "unknown" : clientKey;
	}

	private static void prune(Deque<Instant> window, Instant now) {
		Instant cutoff = now.minus(WINDOW);
		while (!window.isEmpty() && window.peekFirst().isBefore(cutoff)) {
			window.removeFirst();
		}
	}
}
