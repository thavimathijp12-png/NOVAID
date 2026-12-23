package com.novaid.dto;

import java.time.Instant;

public record HealthResponse(
        String status,
        String application,
        String version,
        String environment,
        String database,
        Instant timestamp,
        long databaseLatencyMs
) {
    public HealthResponse(
            String status,
            String application,
            String version,
            String environment,
            String database,
            Instant timestamp) {
        this(status, application, version, environment, database, timestamp, 0L);
    }
}
