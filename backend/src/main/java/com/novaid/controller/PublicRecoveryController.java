package com.novaid.controller;

import com.novaid.dto.PublicRecoverySubmissionResponse;
import com.novaid.dto.SubmitRecoveryRequest;
import com.novaid.service.RecoveryRequestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/recovery-requests")
public class PublicRecoveryController {

    private final RecoveryRequestService recoveryRequestService;

    public PublicRecoveryController(RecoveryRequestService recoveryRequestService) {
        this.recoveryRequestService = recoveryRequestService;
    }

    @PostMapping
    public ResponseEntity<PublicRecoverySubmissionResponse> submitRecoveryRequest(
            @Valid @RequestBody SubmitRecoveryRequest request) {
        PublicRecoverySubmissionResponse response =
                recoveryRequestService.submitPublicRecoveryRequest(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
