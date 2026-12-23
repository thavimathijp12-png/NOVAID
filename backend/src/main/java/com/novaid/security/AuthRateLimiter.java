package com.novaid.security;

import com.novaid.config.AppProperties;
import com.novaid.exception.RateLimitExceededException;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * In-memory IP-based sliding-window rate limiter for authentication endpoints.
 * Tracks failed login attempts separately so valid users are never locked out after successful authentication.
 */
@Component
public class AuthRateLimiter {

    private static final int MAX_TRACKED_KEYS = 10_000;
    private static final Pattern SAFE_IP_PATTERN = Pattern.compile("^[0-9a-fA-F:.]{2,64}$");

    private final AppProperties appProperties;
    private final Clock clock;
    private final Map<String, Deque<Instant>> failedLoginBuckets = new ConcurrentHashMap<>();
    private final Map<String, Deque<Instant>> registrationBuckets = new ConcurrentHashMap<>();

    @Autowired
    public AuthRateLimiter(AppProperties appProperties) {
        this(appProperties, Clock.systemUTC());
    }

    public AuthRateLimiter(AppProperties appProperties, Clock clock) {
        this.appProperties = appProperties;
        this.clock = clock;
    }

    public String resolveClientIp(HttpServletRequest request) {
        if (request == null) {
            return "unknown";
        }
        if (appProperties.getAuth().isTrustForwardedHeaders()) {
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                String firstHop = forwarded.split(",")[0].trim();
                if (SAFE_IP_PATTERN.matcher(firstHop).matches()) {
                    return firstHop;
                }
            }
        }
        String remoteAddr = request.getRemoteAddr();
        if (remoteAddr == null || remoteAddr.isBlank()) {
            return "unknown";
        }
        return remoteAddr.trim();
    }

    public void assertLoginAllowed(String clientIp) {
        int windowMinutes = Math.max(1, appProperties.getAuth().getLoginWindowMinutes());
        int maxAttempts = Math.max(1, appProperties.getAuth().getMaxFailedLoginAttemptsPerIp());
        Instant now = clock.instant();
        Instant cutoff = now.minus(windowMinutes, ChronoUnit.MINUTES);

        String key = normalizeKey(clientIp);
        Deque<Instant> bucket = failedLoginBuckets.get(key);
        if (bucket == null) {
            return;
        }
        synchronized (bucket) {
            pruneOlderThan(bucket, cutoff);
            if (bucket.size() >= maxAttempts) {
                long retryAfter = computeRetryAfterSeconds(bucket.peekFirst(), windowMinutes, now);
                throw new RateLimitExceededException(
                        "Too many failed login attempts from this network. Please wait a few minutes and try again.",
                        retryAfter);
            }
        }
    }

    public void recordLoginFailure(String clientIp) {
        int windowMinutes = Math.max(1, appProperties.getAuth().getLoginWindowMinutes());
        Instant now = clock.instant();
        Instant cutoff = now.minus(windowMinutes, ChronoUnit.MINUTES);

        evictIfOverCapacity(failedLoginBuckets, cutoff);
        Deque<Instant> bucket = failedLoginBuckets.computeIfAbsent(normalizeKey(clientIp), k -> new ArrayDeque<>());
        synchronized (bucket) {
            pruneOlderThan(bucket, cutoff);
            bucket.addLast(now);
        }
    }

    public void recordLoginSuccess(String clientIp) {
        failedLoginBuckets.remove(normalizeKey(clientIp));
    }

    public void checkAndRecordRegistration(String clientIp) {
        int windowMinutes = Math.max(1, appProperties.getAuth().getRegisterWindowMinutes());
        int maxAttempts = Math.max(1, appProperties.getAuth().getMaxRegisterAttemptsPerIp());
        Instant now = clock.instant();
        Instant cutoff = now.minus(windowMinutes, ChronoUnit.MINUTES);

        evictIfOverCapacity(registrationBuckets, cutoff);
        Deque<Instant> bucket = registrationBuckets.computeIfAbsent(normalizeKey(clientIp), k -> new ArrayDeque<>());
        synchronized (bucket) {
            pruneOlderThan(bucket, cutoff);
            if (bucket.size() >= maxAttempts) {
                long retryAfter = computeRetryAfterSeconds(bucket.peekFirst(), windowMinutes, now);
                throw new RateLimitExceededException(
                        "Too many registration attempts from this network. Please try again later.",
                        retryAfter);
            }
            bucket.addLast(now);
        }
    }

    private long computeRetryAfterSeconds(Instant oldestAttempt, int windowMinutes, Instant now) {
        if (oldestAttempt == null) {
            return Math.max(1L, windowMinutes * 60L);
        }
        Instant unlockAt = oldestAttempt.plus(windowMinutes, ChronoUnit.MINUTES);
        long remaining = ChronoUnit.SECONDS.between(now, unlockAt);
        return Math.max(1L, remaining);
    }

    private void pruneOlderThan(Deque<Instant> bucket, Instant cutoff) {
        while (!bucket.isEmpty() && bucket.peekFirst().isBefore(cutoff)) {
            bucket.removeFirst();
        }
    }

    private void evictIfOverCapacity(Map<String, Deque<Instant>> buckets, Instant cutoff) {
        if (buckets.size() < MAX_TRACKED_KEYS) {
            return;
        }
        buckets.entrySet().removeIf(entry -> {
            Deque<Instant> q = entry.getValue();
            synchronized (q) {
                pruneOlderThan(q, cutoff);
                return q.isEmpty();
            }
        });
    }

    private String normalizeKey(String clientIp) {
        return (clientIp == null || clientIp.isBlank()) ? "unknown" : clientIp.trim();
    }
}
