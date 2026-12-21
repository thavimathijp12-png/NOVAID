package com.novaid.dto;

import com.novaid.entity.RecoveryStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateRecoveryStatusRequest(
        @NotNull(message = "Recovery status is required.")
        RecoveryStatus status,

        @Size(max = 1000, message = "Owner notes must not exceed 1000 characters.")
        String ownerNotes
) {
}
