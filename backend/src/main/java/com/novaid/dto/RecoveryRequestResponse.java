package com.novaid.dto;

import com.novaid.entity.ItemStatus;
import com.novaid.entity.RecoveryRequest;
import com.novaid.entity.RecoveryStatus;
import java.time.Instant;

public record RecoveryRequestResponse(
        Long id,
        Long itemId,
        String uniqueItemCode,
        String itemName,
        ItemStatus itemStatus,
        String finderName,
        String finderEmail,
        String finderPhone,
        String foundLocation,
        String message,
        RecoveryStatus status,
        String ownerNotes,
        Instant acceptedAt,
        Instant rejectedAt,
        Instant recoveredAt,
        Instant reviewedAt,
        Instant createdAt,
        Instant updatedAt
) {
    public static RecoveryRequestResponse from(RecoveryRequest req) {
        return new RecoveryRequestResponse(
                req.getId(),
                req.getItem().getId(),
                req.getItem().getUniqueItemCode(),
                req.getItem().getName(),
                req.getItem().getStatus(),
                req.getFinderName(),
                req.getFinderEmail(),
                req.getFinderPhone(),
                req.getFoundLocation(),
                req.getMessage(),
                req.getStatus(),
                req.getOwnerNotes(),
                req.getAcceptedAt(),
                req.getRejectedAt(),
                req.getRecoveredAt(),
                req.getReviewedAt(),
                req.getCreatedAt(),
                req.getUpdatedAt());
    }
}
