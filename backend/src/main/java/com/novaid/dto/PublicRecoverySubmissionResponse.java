package com.novaid.dto;

import com.novaid.entity.RecoveryRequest;
import com.novaid.entity.RecoveryStatus;
import java.time.Instant;

/**
 * Privacy-safe confirmation returned to public finders after submitting a recovery report.
 * Never exposes owner email, phone, name, city, or internal IDs.
 */
public record PublicRecoverySubmissionResponse(
        Long requestId,
        String itemName,
        String uniqueItemCode,
        RecoveryStatus status,
        Instant submittedAt
) {
    public static PublicRecoverySubmissionResponse from(RecoveryRequest request) {
        return new PublicRecoverySubmissionResponse(
                request.getId(),
                request.getItem().getName(),
                request.getItem().getUniqueItemCode(),
                request.getStatus(),
                request.getCreatedAt());
    }
}
