package com.novaid.dto;

import com.novaid.entity.DigitalItem;
import com.novaid.entity.ItemStatus;
import java.time.Instant;

/**
 * Privacy-safe projection returned to unauthenticated QR scanners.
 * Never exposes owner email, phone, address, password, or internal user/item IDs.
 */
public record PublicQrItemResponse(
        String publicToken,
        String uniqueItemCode,
        String itemName,
        String category,
        String brand,
        String model,
        String description,
        String imageUrl,
        ItemStatus status,
        boolean lostModeActive,
        Instant lostAt,
        String lostMessage,
        String ownerAlias
) {
    private static final String HIDDEN_DESCRIPTION = "Protected item description hidden by owner.";
    private static final String OWNER_ALIAS = "Verified NOVAID Owner";

    public static PublicQrItemResponse from(DigitalItem item) {
        String safeDescription = item.isShowPublicDescription()
                ? item.getDescription()
                : HIDDEN_DESCRIPTION;
        String safeImageUrl = (item.getImageUrl() != null && item.getImageUrl().startsWith("data:image/"))
                ? item.getImageUrl()
                : null;
        boolean isLost = item.isLostModeActive();
        Instant safeLostAt = isLost ? item.getLostAt() : null;
        String safeLostMessage = isLost ? item.getLostMessage() : null;

        return new PublicQrItemResponse(
                item.getPublicToken(),
                item.getUniqueItemCode(),
                item.getName(),
                item.getCategory().getDisplayName(),
                item.getBrand(),
                item.getModel(),
                safeDescription,
                safeImageUrl,
                item.getStatus(),
                isLost,
                safeLostAt,
                safeLostMessage,
                OWNER_ALIAS);
    }
}
