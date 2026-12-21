package com.novaid.service;

import com.novaid.dto.DashboardSummaryResponse;

public interface DashboardService {

    DashboardSummaryResponse getOwnerSummary(String ownerEmail);
}
