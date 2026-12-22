package com.novaid.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

public record LostModeRequest(
        @NotNull(message = "lostModeActive flag is required.")
        Boolean lostModeActive,

        Instant lostAt,

        @Size(max = 500, message = "Lost message must not exceed 500 characters.")
        String lostMessage
) {
    public LostModeRequest {
        if (lostMessage != null) {
            lostMessage = lostMessage.trim();
        }
    }
}
