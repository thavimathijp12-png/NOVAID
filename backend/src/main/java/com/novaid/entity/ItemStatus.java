package com.novaid.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.novaid.exception.BadRequestException;
import java.util.Arrays;

public enum ItemStatus {
    ACTIVE,
    LOST,
    RECOVERED,
    ARCHIVED;

    @JsonCreator
    public static ItemStatus fromValue(String value) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("Item status is required.");
        }
        String trimmed = value.trim();
        return Arrays.stream(values())
                .filter(s -> s.name().equalsIgnoreCase(trimmed))
                .findFirst()
                .orElseThrow(() -> new BadRequestException(
                        "Unsupported item status: " + trimmed));
    }
}
