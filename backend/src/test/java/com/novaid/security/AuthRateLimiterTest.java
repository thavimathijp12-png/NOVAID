package com.novaid.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.novaid.config.AppProperties;
import com.novaid.exception.RateLimitExceededException;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class AuthRateLimiterTest {

    @Test
    void loginRateLimiterEnforcesFailedThresholdExpiresWindowAndResetsOnSuccess() {
        AppProperties props = new AppProperties();
        props.getAuth().setLoginWindowMinutes(5);
        props.getAuth().setMaxFailedLoginAttemptsPerIp(3);

        MutableClock clock = new MutableClock(Instant.parse("2026-12-22T12:00:00Z"));
        AuthRateLimiter limiter = new AuthRateLimiter(props, clock);
        String ip = "203.0.113.10";

        // 2 failures still allow retry, 3rd failure triggers lock on next assert
        limiter.assertLoginAllowed(ip);
        limiter.recordLoginFailure(ip);
        limiter.recordLoginFailure(ip);
        assertThatCode(() -> limiter.assertLoginAllowed(ip)).doesNotThrowAnyException();

        // Successful login clears failed counter so valid user is never locked out
        limiter.recordLoginSuccess(ip);
        limiter.recordLoginFailure(ip);
        limiter.recordLoginFailure(ip);
        assertThatCode(() -> limiter.assertLoginAllowed(ip)).doesNotThrowAnyException();

        // Reaching limit blocks IP with Retry-After seconds until sliding window expires
        limiter.recordLoginFailure(ip);
        assertThatThrownBy(() -> limiter.assertLoginAllowed(ip))
                .isInstanceOfSatisfying(RateLimitExceededException.class, ex ->
                        assertThat(ex.getRetryAfterSeconds()).isBetween(1L, 300L));

        // Another IP remains completely unaffected
        assertThatCode(() -> limiter.assertLoginAllowed("203.0.113.11")).doesNotThrowAnyException();

        // Advance past 5-minute window -> expired entries are pruned
        clock.advanceMinutes(6);
        assertThatCode(() -> limiter.assertLoginAllowed(ip)).doesNotThrowAnyException();
    }

    @Test
    void registrationRateLimiterEnforcesWindowAndRetryAfterSeconds() {
        AppProperties props = new AppProperties();
        props.getAuth().setRegisterWindowMinutes(10);
        props.getAuth().setMaxRegisterAttemptsPerIp(2);

        MutableClock clock = new MutableClock(Instant.parse("2026-12-22T12:00:00Z"));
        AuthRateLimiter limiter = new AuthRateLimiter(props, clock);
        String ip = "198.51.100.77";

        limiter.checkAndRecordRegistration(ip);
        limiter.checkAndRecordRegistration(ip);

        assertThatThrownBy(() -> limiter.checkAndRecordRegistration(ip))
                .isInstanceOfSatisfying(RateLimitExceededException.class, ex ->
                        assertThat(ex.getRetryAfterSeconds()).isEqualTo(600L));

        clock.advanceMinutes(11);
        assertThatCode(() -> limiter.checkAndRecordRegistration(ip)).doesNotThrowAnyException();
    }

    @Test
    void proxyHeadersAreIgnoredByDefaultAndValidatedWhenExplicitlyTrusted() {
        AppProperties props = new AppProperties();
        AuthRateLimiter untrustedLimiter = new AuthRateLimiter(props);

        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setRemoteAddr("198.51.100.5");
        req.addHeader("X-Forwarded-For", "1.2.3.4, 10.0.0.1");

        // Default trustForwardedHeaders=false prevents spoofing via X-Forwarded-For
        assertThat(untrustedLimiter.resolveClientIp(req)).isEqualTo("198.51.100.5");

        // Trusted mode extracts validated first hop and falls back if malformed
        props.getAuth().setTrustForwardedHeaders(true);
        assertThat(untrustedLimiter.resolveClientIp(req)).isEqualTo("1.2.3.4");

        MockHttpServletRequest badHeaderReq = new MockHttpServletRequest();
        badHeaderReq.setRemoteAddr("198.51.100.6");
        badHeaderReq.addHeader("X-Forwarded-For", "malicious script value!");
        assertThat(untrustedLimiter.resolveClientIp(badHeaderReq)).isEqualTo("198.51.100.6");
    }

    private static final class MutableClock extends Clock {
        private Instant current;

        private MutableClock(Instant initial) {
            this.current = initial;
        }

        void advanceMinutes(long minutes) {
            this.current = this.current.plus(minutes, ChronoUnit.MINUTES);
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current;
        }
    }
}
