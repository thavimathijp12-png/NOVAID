package com.novaid.dto;

import com.novaid.entity.DigitalItem;
import com.novaid.entity.ItemStatus;
import java.time.Instant;

public record QrDetailsResponse(
        Long itemId,
        String itemName,
        String uniqueItemCode,
        String publicToken,
        String recoveryUrl,
        ItemStatus status,
        boolean lostModeActive,
        String qrImageUrl,
        Instant createdAt,
        Instant updatedAt
) {
    public static QrDetailsResponse from(DigitalItem item, String recoveryUrl, String qrImageUrl) {
        return new QrDetailsResponse(
                item.getId(),
                item.getName(),
                item.getUniqueItemCode(),
                item.getPublicToken(),
                recoveryUrl,
                item.getStatus(),
                item.isLostModeActive(),
                qrImageUrl,
                item.getCreatedAt(),
                item.getUpdatedAt());
    }
}
