package com.novaid.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.novaid.exception.BadRequestException;
import java.util.Arrays;

public enum RecoveryStatus {
    PENDING,
    ACCEPTED,
    IN_PROGRESS,
    RECOVERED,
    REJECTED;

    @JsonCreator
    public static RecoveryStatus fromValue(String value) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("Recovery status is required.");
        }
        String trimmed = value.trim();
        return Arrays.stream(values())
                .filter(s -> s.name().equalsIgnoreCase(trimmed))
                .findFirst()
                .orElseThrow(() -> new BadRequestException(
                        "Unsupported recovery status: " + trimmed));
    }
}
