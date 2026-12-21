package com.novaid.dto;

import java.util.List;

public record DashboardSummaryResponse(
        long totalItems,
        long activeItems,
        long lostItems,
        long recoveredItems,
        long pendingRecoveryRequests,
        long unreadNotifications,
        List<ItemResponse> recentItems,
        List<NotificationResponse> recentActivity,
        RecoveryBreakdown recoveryBreakdown
) {
    public record RecoveryBreakdown(
            long pending,
            long accepted,
            long inProgress,
            long recovered,
            long rejected
    ) {
    }
}
