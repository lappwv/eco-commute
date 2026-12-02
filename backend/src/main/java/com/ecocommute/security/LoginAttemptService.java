package com.ecocommute.security;

import com.ecocommute.exception.TooManyAttemptsException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limita los inicios de sesion fallidos por correo (HU02): tras N fallos dentro de la ventana,
 * el correo queda bloqueado hasta que el fallo mas antiguo salga de la ventana. En memoria,
 * suficiente para una sola instancia del backend.
 */
@Service
public class LoginAttemptService {

    static final String BLOCKED_MESSAGE = "Demasiados intentos fallidos. Espera unos minutos e intenta de nuevo";

    private final int maxAttempts;
    private final Duration window;
    private final Clock clock;
    private final Map<String, Deque<Instant>> failures = new ConcurrentHashMap<>();

    @Autowired
    public LoginAttemptService(@Value("${app.security.login.max-attempts:5}") int maxAttempts,
                               @Value("${app.security.login.window-minutes:15}") long windowMinutes) {
        this(maxAttempts, Duration.ofMinutes(windowMinutes), Clock.systemUTC());
    }

    LoginAttemptService(int maxAttempts, Duration window, Clock clock) {
        this.maxAttempts = maxAttempts;
        this.window = window;
        this.clock = clock;
    }

    /** Lanza 429 si el correo ya agoto sus intentos. */
    public void checkAllowed(String email) {
        Deque<Instant> attempts = recentFailures(key(email));
        if (attempts.size() >= maxAttempts) {
            Instant unlockAt = attempts.peekFirst().plus(window);
            long minutes = Math.max(1, (long) Math.ceil(Duration.between(clock.instant(), unlockAt).toSeconds() / 60.0));
            throw new TooManyAttemptsException(BLOCKED_MESSAGE, minutes);
        }
    }

    public void recordFailure(String email) {
        Deque<Instant> attempts = recentFailures(key(email));
        synchronized (attempts) {
            attempts.addLast(clock.instant());
        }
    }

    public void reset(String email) {
        failures.remove(key(email));
    }

    private Deque<Instant> recentFailures(String key) {
        Deque<Instant> attempts = failures.computeIfAbsent(key, k -> new ArrayDeque<>());
        Instant limit = clock.instant().minus(window);
        synchronized (attempts) {
            while (!attempts.isEmpty() && !attempts.peekFirst().isAfter(limit)) {
                attempts.pollFirst();
            }
        }
        return attempts;
    }

    private static String key(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
