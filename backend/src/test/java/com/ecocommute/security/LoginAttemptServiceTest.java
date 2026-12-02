package com.ecocommute.security;

import com.ecocommute.exception.TooManyAttemptsException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

class LoginAttemptServiceTest {

    private static class MutableClock extends Clock {
        Instant now = Instant.parse("2026-12-02T10:00:00Z");
        @Override public ZoneOffset getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(java.time.ZoneId zone) { return this; }
        @Override public Instant instant() { return now; }
    }

    @Test
    @DisplayName("Bloquea al quinto fallo y libera cuando pasa la ventana")
    void blocksAndUnlocksAfterWindow() {
        MutableClock clock = new MutableClock();
        LoginAttemptService service = new LoginAttemptService(5, Duration.ofMinutes(15), clock);
        for (int i = 0; i < 4; i++) {
            service.recordFailure("Ana@Mail.com");
        }
        assertDoesNotThrow(() -> service.checkAllowed("ana@mail.com"));
        service.recordFailure(" ana@mail.com ");

        TooManyAttemptsException ex = assertThrows(TooManyAttemptsException.class,
                () -> service.checkAllowed("ana@mail.com"));
        assertEquals(15, ex.getRetryAfterMinutes());

        clock.now = clock.now.plus(Duration.ofMinutes(16));
        assertDoesNotThrow(() -> service.checkAllowed("ana@mail.com"));
    }

    @Test
    @DisplayName("Un login correcto reinicia el contador")
    void resetClearsFailures() {
        LoginAttemptService service = new LoginAttemptService(2, Duration.ofMinutes(15), new MutableClock());
        service.recordFailure("luis@mail.com");
        service.recordFailure("luis@mail.com");
        service.reset("luis@mail.com");
        assertDoesNotThrow(() -> service.checkAllowed("luis@mail.com"));
    }
}
