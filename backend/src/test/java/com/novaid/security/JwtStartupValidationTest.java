package com.novaid.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;

class JwtStartupValidationTest {

    @Configuration
    @EnableConfigurationProperties(JwtProperties.class)
    static class JwtConfigTestStub {
    }

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(JwtConfigTestStub.class, JwtService.class);

    @Test
    void failsStartupWhenJwtSecretIsMissing() {
        contextRunner
                .withPropertyValues("app.security.jwt.secret=")
                .run(context -> {
                    assertThat(context).hasFailed();
                    assertThat(context.getStartupFailure())
                            .hasRootCauseInstanceOf(IllegalStateException.class)
                            .hasRootCauseMessage("JWT_SECRET environment variable is not configured.");
                });
    }

    @Test
    void failsStartupWhenJwtSecretIsShorterThan32BytesWithoutLeakingSecret() {
        String weakSecret = "too-short-secret-123";
        contextRunner
                .withPropertyValues("app.security.jwt.secret=" + weakSecret)
                .run(context -> {
                    assertThat(context).hasFailed();
                    Throwable root = context.getStartupFailure();
                    assertThat(root).hasRootCauseInstanceOf(IllegalStateException.class);
                    assertThat(root.getCause().getMessage())
                            .contains("at least 32 bytes")
                            .doesNotContain(weakSecret);
                });
    }

    @Test
    void startsSuccessfullyWhenJwtSecretMeetsMinimumLength() {
        contextRunner
                .withPropertyValues(
                        "app.security.jwt.secret=valid-secure-signing-secret-at-least-32-bytes")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context).hasSingleBean(JwtService.class);
                });
    }
}
