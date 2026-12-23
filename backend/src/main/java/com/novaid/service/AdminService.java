package com.novaid.service;

import com.novaid.dto.ActivityLogResponse;
import com.novaid.dto.AdminItemSummaryResponse;
import com.novaid.dto.AdminOverviewResponse;
import com.novaid.dto.AdminRecoverySummaryResponse;
import com.novaid.dto.AdminUserSummaryResponse;
import com.novaid.dto.PagedResponse;

public interface AdminService {

    AdminOverviewResponse getOverview();

    PagedResponse<AdminUserSummaryResponse> listUsers(
            String search, String role, Boolean active, int page, int size, String sortBy, String sortDir);

    AdminUserSummaryResponse toggleUserStatus(String adminEmail, Long userId);

    PagedResponse<AdminItemSummaryResponse> listItems(
            String search, String category, String status, int page, int size, String sortBy, String sortDir);

    PagedResponse<AdminRecoverySummaryResponse> listRecoveryRequests(
            String status, String search, int page, int size, String sortBy, String sortDir);

    PagedResponse<ActivityLogResponse> listActivityLogs(String action, String search, int page, int size);

    byte[] exportActivityLogsCsv(String action, String search);
}
