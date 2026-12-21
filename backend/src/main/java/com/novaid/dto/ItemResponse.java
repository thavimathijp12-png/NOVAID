package com.novaid.dto;

import com.novaid.entity.DigitalItem;
import com.novaid.entity.ItemStatus;
import java.time.Instant;

public record ItemResponse(
        Long id,
        String uniqueItemCode,
        String publicToken,
        String name,
        String category,
        String brand,
        String model,
        String description,
        String imageUrl,
        ItemStatus status,
        boolean lostModeActive,
        Instant lostAt,
        String lostMessage,
        boolean showPublicDescription,
        Instant createdAt,
        Instant updatedAt
) {
    public static ItemResponse from(DigitalItem item) {
        return new ItemResponse(
                item.getId(),
                item.getUniqueItemCode(),
                item.getPublicToken(),
                item.getName(),
                item.getCategory().getDisplayName(),
                item.getBrand(),
                item.getModel(),
                item.getDescription(),
                item.getImageUrl(),
                item.getStatus(),
                item.isLostModeActive(),
                item.getLostAt(),
                item.getLostMessage(),
                item.isShowPublicDescription(),
                item.getCreatedAt(),
                item.getUpdatedAt());
    }
}
