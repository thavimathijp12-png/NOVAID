package com.novaid.dto;

import com.novaid.entity.Notification;
import com.novaid.entity.NotificationType;
import java.time.Instant;

public record NotificationResponse(
        Long id,
        NotificationType type,
        String title,
        String message,
        Long relatedItemId,
        Long relatedRequestId,
        boolean read,
        Instant readAt,
        Instant createdAt
) {
    public static NotificationResponse from(Notification n) {
        return new NotificationResponse(
                n.getId(),
                n.getType(),
                n.getTitle(),
                n.getMessage(),
                n.getRelatedItemId(),
                n.getRelatedRequestId(),
                n.isRead(),
                n.getReadAt(),
                n.getCreatedAt());
    }
}
