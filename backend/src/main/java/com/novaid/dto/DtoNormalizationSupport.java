package com.novaid.dto;

import java.util.Locale;

/**
 * Shared input normalization helpers and validation patterns for request DTOs.
 * Never apply to credential or password fields.
 */
final class DtoNormalizationSupport {

    static final String OPTIONAL_PHONE_REGEX = "^$|^[+0-9()\\s.-]{7,25}$";
    static final String PUBLIC_TOKEN_REGEX = "^[a-zA-Z0-9_-]{4,64}$";

    private DtoNormalizationSupport() {
    }

    static String trim(String value) {
        return value == null ? null : value.trim();
    }

    static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    static String normalizeEmail(String value) {
        return value == null ? null : value.trim().toLowerCase(Locale.ROOT);
    }
}
