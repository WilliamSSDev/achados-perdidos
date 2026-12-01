package com.academic.lostandfound.application.service.auth.infra.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Per-IP fixed windows. Counters are local to this application instance. */
@Component
public class AuthRateLimiter {
    private final Clock clock;
    private final Policy loginPolicy;
    private final Policy registerPolicy;
    private final int maxTrackedClients;
    private final Map<ClientKey, AttemptWindow> windows = new HashMap<>();
    private Instant nextCleanup = Instant.MIN;

    @Autowired
    public AuthRateLimiter(
            @Value("${security.rate-limit.login.max-attempts:10}") int loginAttempts,
            @Value("${security.rate-limit.login.window-seconds:60}") long loginWindowSeconds,
            @Value("${security.rate-limit.register.max-attempts:5}") int registerAttempts,
            @Value("${security.rate-limit.register.window-seconds:900}") long registerWindowSeconds,
            @Value("${security.rate-limit.max-tracked-clients:10000}") int maxTrackedClients) {
        this(Clock.systemUTC(), new Policy(loginAttempts, Duration.ofSeconds(loginWindowSeconds)),
                new Policy(registerAttempts, Duration.ofSeconds(registerWindowSeconds)), maxTrackedClients);
    }

    AuthRateLimiter(Clock clock, Policy loginPolicy, Policy registerPolicy, int maxTrackedClients) {
        if (maxTrackedClients < 1) {
            throw new IllegalArgumentException("The maximum number of tracked clients must be positive.");
        }
        this.clock = clock;
        this.loginPolicy = loginPolicy;
        this.registerPolicy = registerPolicy;
        this.maxTrackedClients = maxTrackedClients;
    }

    /** Returns zero when allowed, or the seconds to wait before trying again. */
    public synchronized long retryAfterSeconds(String path, String clientAddress) {
        Policy policy = switch (path) {
            case "/auth/login" -> loginPolicy;
            case "/auth/register" -> registerPolicy;
            default -> throw new IllegalArgumentException("Unsupported authentication route: " + path);
        };
        Instant now = clock.instant();
        removeExpiredWindows(now);

        var key = new ClientKey(path, clientAddress);
        AttemptWindow window = windows.get(key);
        if (window == null || !now.isBefore(window.expiresAt)) {
            if (window == null && windows.size() >= maxTrackedClients) {
                // Keep memory bounded without evicting active limits and allowing a bypass.
                return 60;
            }
            window = new AttemptWindow(now.plus(policy.duration()));
            windows.put(key, window);
        }

        if (window.attempts >= policy.maxAttempts()) {
            long remainingMillis = Duration.between(now, window.expiresAt).toMillis();
            return Math.max(1, (remainingMillis + 999) / 1000);
        }

        window.attempts++;
        return 0;
    }

    private void removeExpiredWindows(Instant now) {
        if (!now.isBefore(nextCleanup)) {
            windows.values().removeIf(window -> !now.isBefore(window.expiresAt));
            nextCleanup = now.plusSeconds(60);
        }
    }

    record Policy(int maxAttempts, Duration duration) {
        Policy {
            if (maxAttempts < 1 || duration.isZero() || duration.isNegative()) {
                throw new IllegalArgumentException("Rate limits require positive attempts and window duration.");
            }
        }
    }

    private record ClientKey(String path, String address) {}

    private static final class AttemptWindow {
        private final Instant expiresAt;
        private int attempts;

        private AttemptWindow(Instant expiresAt) {
            this.expiresAt = expiresAt;
        }
    }
}
