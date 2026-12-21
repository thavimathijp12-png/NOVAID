package com.novaid.dto;

import com.novaid.entity.ActivityLog;
import java.time.Instant;

public record ActivityLogResponse(
        Long id,
        String actorEmail,
        Long actorUserId,
        String action,
        String target,
        String detail,
        Instant timestamp
) {
    public static ActivityLogResponse from(ActivityLog log) {
        return new ActivityLogResponse(
                log.getId(),
                log.getActorEmail(),
                log.getActorUserId(),
                log.getAction(),
                log.getTarget(),
                log.getDetail(),
                log.getTimestamp());
    }
}
