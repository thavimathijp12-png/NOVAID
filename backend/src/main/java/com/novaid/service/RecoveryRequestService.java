package com.novaid.service;

import com.novaid.dto.PagedResponse;
import com.novaid.dto.PublicRecoverySubmissionResponse;
import com.novaid.dto.RecoveryRequestResponse;
import com.novaid.dto.SubmitRecoveryRequest;
import com.novaid.dto.UpdateRecoveryStatusRequest;

public interface RecoveryRequestService {

    PublicRecoverySubmissionResponse submitPublicRecoveryRequest(SubmitRecoveryRequest request);

    PagedResponse<RecoveryRequestResponse> listMyRecoveryRequests(
            String ownerEmail,
            String status,
            Long itemId,
            int page,
            int size,
            String sortBy,
            String sortDir);

    RecoveryRequestResponse getMyRecoveryRequestById(String ownerEmail, Long requestId);

    RecoveryRequestResponse updateRecoveryStatus(
            String ownerEmail, Long requestId, UpdateRecoveryStatusRequest request);
}
