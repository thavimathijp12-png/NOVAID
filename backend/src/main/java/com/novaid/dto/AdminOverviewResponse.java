package com.novaid.dto;

import java.util.List;

public record AdminOverviewResponse(
        long totalUsers,
        long activeUsers,
        long suspendedUsers,
        long totalItems,
        long activeItems,
        long lostItems,
        long recoveredItems,
        long archivedItems,
        long totalRecoveryRequests,
        long pendingRecoveries,
        long acceptedRecoveries,
        long inProgressRecoveries,
        long recoveredRequests,
        long rejectedRecoveries,
        List<ActivityLogResponse> recentLogs
) {
}
