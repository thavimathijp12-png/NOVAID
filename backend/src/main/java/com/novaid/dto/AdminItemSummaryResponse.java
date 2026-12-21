package com.novaid.dto;

import com.novaid.entity.DigitalItem;
import com.novaid.entity.ItemStatus;
import java.time.Instant;

public record AdminItemSummaryResponse(
        Long id,
        String uniqueItemCode,
        String publicToken,
        String name,
        String category,
        String brand,
        String model,
        ItemStatus status,
        boolean lostModeActive,
        Long ownerId,
        String ownerName,
        String ownerEmail,
        Instant createdAt,
        Instant updatedAt
) {
    public static AdminItemSummaryResponse from(DigitalItem item) {
        return new AdminItemSummaryResponse(
                item.getId(),
                item.getUniqueItemCode(),
                item.getPublicToken(),
                item.getName(),
                item.getCategory().getDisplayName(),
                item.getBrand(),
                item.getModel(),
                item.getStatus(),
                item.isLostModeActive(),
                item.getOwner().getId(),
                item.getOwner().getFullName(),
                item.getOwner().getEmail(),
                item.getCreatedAt(),
                item.getUpdatedAt());
    }
}
