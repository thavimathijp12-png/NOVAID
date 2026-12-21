package com.novaid.controller;

import com.novaid.dto.PagedResponse;
import com.novaid.dto.RecoveryActionRequest;
import com.novaid.dto.RecoveryRequestResponse;
import com.novaid.dto.UpdateRecoveryStatusRequest;
import com.novaid.entity.RecoveryStatus;
import com.novaid.security.UserPrincipal;
import com.novaid.service.RecoveryRequestService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/recovery-requests")
public class RecoveryRequestController {

    private final RecoveryRequestService recoveryRequestService;

    public RecoveryRequestController(RecoveryRequestService recoveryRequestService) {
        this.recoveryRequestService = recoveryRequestService;
    }

    @GetMapping
    public ResponseEntity<PagedResponse<RecoveryRequestResponse>> listMyRecoveryRequests(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long itemId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        return ResponseEntity.ok(recoveryRequestService.listMyRecoveryRequests(
                principal.getUsername(), status, itemId, page, size, sortBy, sortDir));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RecoveryRequestResponse> getRecoveryRequestById(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ResponseEntity.ok(
                recoveryRequestService.getMyRecoveryRequestById(principal.getUsername(), id));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<RecoveryRequestResponse> updateRecoveryStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateRecoveryStatusRequest request) {
        return ResponseEntity.ok(
                recoveryRequestService.updateRecoveryStatus(principal.getUsername(), id, request));
    }

    @PostMapping("/{id}/accept")
    public ResponseEntity<RecoveryRequestResponse> acceptRecoveryRequest(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody(required = false) RecoveryActionRequest body) {
        String notes = body != null ? body.ownerNotes() : null;
        return ResponseEntity.ok(recoveryRequestService.updateRecoveryStatus(
                principal.getUsername(),
                id,
                new UpdateRecoveryStatusRequest(RecoveryStatus.ACCEPTED, notes)));
    }

    @PostMapping("/{id}/reject")
    public ResponseEntity<RecoveryRequestResponse> rejectRecoveryRequest(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody(required = false) RecoveryActionRequest body) {
        String notes = body != null ? body.ownerNotes() : null;
        return ResponseEntity.ok(recoveryRequestService.updateRecoveryStatus(
                principal.getUsername(),
                id,
                new UpdateRecoveryStatusRequest(RecoveryStatus.REJECTED, notes)));
    }

    @PostMapping("/{id}/recover")
    public ResponseEntity<RecoveryRequestResponse> markAsRecovered(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody(required = false) RecoveryActionRequest body) {
        String notes = body != null ? body.ownerNotes() : null;
        return ResponseEntity.ok(recoveryRequestService.updateRecoveryStatus(
                principal.getUsername(),
                id,
                new UpdateRecoveryStatusRequest(RecoveryStatus.RECOVERED, notes)));
    }
}
