package com.novaid.service.impl;

import com.novaid.config.AppProperties;
import com.novaid.dto.HealthResponse;
import com.novaid.service.HealthService;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class HealthServiceImpl implements HealthService {

    private static final Logger log = LoggerFactory.getLogger(HealthServiceImpl.class);

    private final DataSource dataSource;
    private final AppProperties appProperties;
    private final String applicationName;

    public HealthServiceImpl(
            DataSource dataSource,
            AppProperties appProperties,
            @Value("${spring.application.name:novaid-backend}") String applicationName) {
        this.dataSource = dataSource;
        this.appProperties = appProperties;
        this.applicationName = applicationName;
    }

    @Override
    public HealthResponse checkHealth() {
        long startedNanos = System.nanoTime();
        boolean dbUp = isDatabaseReachable();
        long latencyMs = Math.max(0L, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedNanos));
        return new HealthResponse(
                dbUp ? "UP" : "DEGRADED",
                applicationName,
                appProperties.getVersion(),
                appProperties.getEnvironment(),
                dbUp ? "UP" : "DOWN",
                Instant.now(),
                latencyMs);
    }

    private boolean isDatabaseReachable() {
        try (Connection connection = dataSource.getConnection()) {
            return connection.isValid(2);
        } catch (SQLException ex) {
            log.warn("Database health check failed: {}", ex.getMessage());
            return false;
        }
    }
}
