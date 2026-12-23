package com.novaid.controller;

import com.novaid.dto.ActivityLogResponse;
import com.novaid.dto.AdminItemSummaryResponse;
import com.novaid.dto.AdminOverviewResponse;
import com.novaid.dto.AdminRecoverySummaryResponse;
import com.novaid.dto.AdminUserSummaryResponse;
import com.novaid.dto.ApiResponse;
import com.novaid.dto.PagedResponse;
import com.novaid.security.UserPrincipal;
import com.novaid.service.AdminService;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/status")
    public ResponseEntity<ApiResponse<Map<String, String>>> getAdminStatus() {
        return ResponseEntity.ok(
                ApiResponse.ok("Admin console access verified", Map.of("role", "ROLE_ADMIN")));
    }

    @GetMapping("/overview")
    public ResponseEntity<AdminOverviewResponse> getOverview() {
        return ResponseEntity.ok(adminService.getOverview());
    }

    @GetMapping("/users")
    public ResponseEntity<PagedResponse<AdminUserSummaryResponse>> listUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        return ResponseEntity.ok(
                adminService.listUsers(search, role, active, page, size, sortBy, sortDir));
    }

    @PatchMapping("/users/{userId}/toggle-status")
    public ResponseEntity<AdminUserSummaryResponse> toggleUserStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long userId) {
        return ResponseEntity.ok(adminService.toggleUserStatus(principal.getUsername(), userId));
    }

    @GetMapping("/items")
    public ResponseEntity<PagedResponse<AdminItemSummaryResponse>> listItems(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        return ResponseEntity.ok(
                adminService.listItems(search, category, status, page, size, sortBy, sortDir));
    }

    @GetMapping("/recovery-requests")
    public ResponseEntity<PagedResponse<AdminRecoverySummaryResponse>> listRecoveryRequests(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        return ResponseEntity.ok(
                adminService.listRecoveryRequests(status, search, page, size, sortBy, sortDir));
    }

    @GetMapping("/activity-logs")
    public ResponseEntity<PagedResponse<ActivityLogResponse>> listActivityLogs(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminService.listActivityLogs(action, search, page, size));
    }

    @GetMapping(value = "/activity-logs/export", produces = "text/csv")
    public ResponseEntity<byte[]> exportActivityLogsCsv(
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String search) {
        byte[] csvBytes = adminService.exportActivityLogsCsv(action, search);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv; charset=UTF-8"));
        headers.setContentDisposition(
                ContentDisposition.attachment().filename("novaid-activity-logs.csv").build());
        headers.setCacheControl(CacheControl.noStore().mustRevalidate());
        return ResponseEntity.ok().headers(headers).body(csvBytes);
    }
}
