package com.academic.lostandfound.application.service.auth.infra.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

class AuthRateLimiterTest {
    private static final Instant START = Instant.parse("2026-11-30T12:00:00Z");
    private final Clock clock = mock(Clock.class);

    private AuthRateLimiter limiter(int capacity) {
        when(clock.instant()).thenReturn(START);
        return new AuthRateLimiter(clock,
                new AuthRateLimiter.Policy(2, Duration.ofMinutes(1)),
                new AuthRateLimiter.Policy(1, Duration.ofMinutes(15)), capacity);
    }

    @Test
    void limitsEachRouteAndClientIndependently() {
        var limiter = limiter(100);
        assertEquals(0, limiter.retryAfterSeconds("/auth/login", "192.0.2.1"));
        assertEquals(0, limiter.retryAfterSeconds("/auth/login", "192.0.2.1"));
        assertEquals(60, limiter.retryAfterSeconds("/auth/login", "192.0.2.1"));
        assertEquals(0, limiter.retryAfterSeconds("/auth/login", "192.0.2.2"));
        assertEquals(0, limiter.retryAfterSeconds("/auth/register", "192.0.2.1"));
        assertEquals(900, limiter.retryAfterSeconds("/auth/register", "192.0.2.1"));
    }

    @Test
    void blockedRequestsDoNotExtendTheWindowAndRetryAfterRoundsUp() {
        var limiter = limiter(100);
        limiter.retryAfterSeconds("/auth/register", "192.0.2.1");
        when(clock.instant()).thenReturn(START.plusMillis(1500));
        assertEquals(899, limiter.retryAfterSeconds("/auth/register", "192.0.2.1"));
        when(clock.instant()).thenReturn(START.plusSeconds(900));
        assertEquals(0, limiter.retryAfterSeconds("/auth/register", "192.0.2.1"));
    }

    @Test
    void boundsMemoryWithoutEvictingAnActiveLimitAndReclaimsExpiredEntries() {
        var limiter = limiter(1);
        assertEquals(0, limiter.retryAfterSeconds("/auth/register", "192.0.2.1"));
        assertEquals(60, limiter.retryAfterSeconds("/auth/register", "192.0.2.2"));
        assertEquals(900, limiter.retryAfterSeconds("/auth/register", "192.0.2.1"));
        when(clock.instant()).thenReturn(START.plusSeconds(900));
        assertEquals(0, limiter.retryAfterSeconds("/auth/register", "192.0.2.2"));
    }

    @Test
    void concurrentRequestsCannotExceedTheLimit() throws Exception {
        var limiter = limiter(100);
        var allowed = new AtomicInteger();
        try (var executor = Executors.newFixedThreadPool(8)) {
            for (int i = 0; i < 50; i++) {
                executor.submit(() -> {
                    if (limiter.retryAfterSeconds("/auth/login", "192.0.2.1") == 0) {
                        allowed.incrementAndGet();
                    }
                });
            }
        }
        assertEquals(2, allowed.get());
    }
}
