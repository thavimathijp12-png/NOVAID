package com.novaid.dto;

import com.novaid.entity.RecoveryRequest;
import com.novaid.entity.RecoveryStatus;
import java.time.Instant;

public record AdminRecoverySummaryResponse(
        Long id,
        Long itemId,
        String uniqueItemCode,
        String itemName,
        Long ownerId,
        String ownerName,
        String ownerEmail,
        String finderName,
        String finderEmail,
        String foundLocation,
        RecoveryStatus status,
        Instant createdAt,
        Instant updatedAt
) {
    public static AdminRecoverySummaryResponse from(RecoveryRequest req) {
        return new AdminRecoverySummaryResponse(
                req.getId(),
                req.getItem().getId(),
                req.getItem().getUniqueItemCode(),
                req.getItem().getName(),
                req.getOwner().getId(),
                req.getOwner().getFullName(),
                req.getOwner().getEmail(),
                req.getFinderName(),
                req.getFinderEmail(),
                req.getFoundLocation(),
                req.getStatus(),
                req.getCreatedAt(),
                req.getUpdatedAt());
    }
}
