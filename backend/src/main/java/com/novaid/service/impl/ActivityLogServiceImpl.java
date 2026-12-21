package com.novaid.service.impl;

import com.novaid.dto.ActivityLogResponse;
import com.novaid.dto.PagedResponse;
import com.novaid.entity.ActivityLog;
import com.novaid.exception.BadRequestException;
import com.novaid.repository.ActivityLogRepository;
import com.novaid.repository.ActivityLogSpecifications;
import com.novaid.service.ActivityLogService;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ActivityLogServiceImpl implements ActivityLogService {

    private final ActivityLogRepository activityLogRepository;

    public ActivityLogServiceImpl(ActivityLogRepository activityLogRepository) {
        this.activityLogRepository = activityLogRepository;
    }

    @Override
    @Transactional
    public void record(String actorEmail, Long actorUserId, String action, String target, String detail) {
        ActivityLog entry = new ActivityLog();
        entry.setActorEmail(truncate(
                actorEmail == null || actorEmail.isBlank() ? "system" : actorEmail.trim().toLowerCase(Locale.ROOT),
                180));
        entry.setActorUserId(actorUserId);
        entry.setAction(truncate(action == null ? "UNKNOWN" : action.trim().toUpperCase(Locale.ROOT), 80));
        entry.setTarget(truncate(target == null ? "SYSTEM" : target.trim(), 120));
        entry.setDetail(truncate(detail == null ? "" : detail.trim(), 500));
        activityLogRepository.save(entry);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ActivityLogResponse> getRecentLogs() {
        return activityLogRepository.findTop10ByOrderByTimestampDesc().stream()
                .map(ActivityLogResponse::from)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ActivityLogResponse> listLogs(String action, String search, int page, int size) {
        if (page < 0) {
            throw new BadRequestException("Page index must not be negative.");
        }
        if (size < 1 || size > 100) {
            throw new BadRequestException("Page size must be between 1 and 100.");
        }
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "timestamp"));
        return PagedResponse.from(
                activityLogRepository.findAll(ActivityLogSpecifications.withFilters(action, search), pageable)
                        .map(ActivityLogResponse::from));
    }

    private String truncate(String value, int maxLen) {
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }
}
