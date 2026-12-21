package com.novaid.service;

import com.novaid.dto.ActivityLogResponse;
import com.novaid.dto.PagedResponse;
import java.util.List;

public interface ActivityLogService {

    void record(String actorEmail, Long actorUserId, String action, String target, String detail);

    List<ActivityLogResponse> getRecentLogs();

    PagedResponse<ActivityLogResponse> listLogs(String action, String search, int page, int size);
}
