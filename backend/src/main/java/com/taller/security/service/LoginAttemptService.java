package com.taller.security.service;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * Limita intentos fallidos por cuenta sin persistir contraseñas ni direcciones IP.
 * El mapa es LRU y acotado para que cuentas inexistentes no consuman memoria sin límite.
 */
@Service
public class LoginAttemptService {
    private static final int MAX_ENTRIES = 10_000;
    private static final int MAX_FAILURES = 5;
    private static final Duration BLOCK_DURATION = Duration.ofMinutes(15);
    private final Map<String, AttemptState> attempts = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, AttemptState> eldest) {
            return size() > MAX_ENTRIES;
        }
    };

    public synchronized void assertAllowed(String email) {
        AttemptState state = attempts.get(email);
        if (state != null && state.blockedUntil() != null && state.blockedUntil().isAfter(Instant.now())) {
            throw new TooManyLoginAttemptsException();
        }
    }

    public synchronized void registerFailure(String email) {
        Instant now = Instant.now();
        AttemptState previous = attempts.get(email);
        boolean startsNewWindow = previous == null
                || (previous.blockedUntil() != null && !previous.blockedUntil().isAfter(now))
                || previous.firstFailureAt().plus(BLOCK_DURATION).isBefore(now);
        int failures = startsNewWindow ? 1 : previous.failures() + 1;
        Instant firstFailureAt = startsNewWindow ? now : previous.firstFailureAt();
        Instant blockedUntil = failures >= MAX_FAILURES ? now.plus(BLOCK_DURATION) : null;
        attempts.put(email, new AttemptState(failures, firstFailureAt, blockedUntil));
    }

    public synchronized void clear(String email) {
        attempts.remove(email);
    }

    private record AttemptState(int failures, Instant firstFailureAt, Instant blockedUntil) {
    }
}
