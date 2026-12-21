package com.novaid.dto;

import java.time.Instant;

public record HealthResponse(
        String status,
        String application,
        String version,
        String environment,
        String database,
        Instant timestamp
) {
}
