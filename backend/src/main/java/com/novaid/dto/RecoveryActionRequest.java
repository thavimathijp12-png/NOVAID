package com.novaid.dto;

import jakarta.validation.constraints.Size;

public record RecoveryActionRequest(
        @Size(max = 1000, message = "Owner notes must not exceed 1000 characters.")
        String ownerNotes
) {
}
