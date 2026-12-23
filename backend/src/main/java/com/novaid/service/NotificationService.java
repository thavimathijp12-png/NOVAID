package com.novaid.service;

import com.novaid.dto.NotificationResponse;
import com.novaid.dto.PagedResponse;
import com.novaid.dto.UnreadCountResponse;
import com.novaid.entity.NotificationType;
import com.novaid.entity.User;

public interface NotificationService {

    void createNotification(
            User recipient,
            NotificationType type,
            String title,
            String message,
            Long relatedItemId,
            Long relatedRequestId);

    PagedResponse<NotificationResponse> listMyNotifications(
            String ownerEmail, Boolean unreadOnly, int page, int size, String sortDir);

    UnreadCountResponse getUnreadCount(String ownerEmail);

    NotificationResponse markAsRead(String ownerEmail, Long notificationId);

    int markAllAsRead(String ownerEmail);

    int clearReadNotifications(String ownerEmail);
}
