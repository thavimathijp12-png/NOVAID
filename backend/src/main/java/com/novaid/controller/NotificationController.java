package com.novaid.controller;

import com.novaid.dto.ApiResponse;
import com.novaid.dto.NotificationResponse;
import com.novaid.dto.PagedResponse;
import com.novaid.dto.UnreadCountResponse;
import com.novaid.security.UserPrincipal;
import com.novaid.service.NotificationService;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<PagedResponse<NotificationResponse>> listNotifications(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Boolean unreadOnly,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "desc") String sortDir) {
        return ResponseEntity.ok(notificationService.listMyNotifications(
                principal.getUsername(), unreadOnly, page, size, sortDir));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<UnreadCountResponse> getUnreadCount(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(notificationService.getUnreadCount(principal.getUsername()));
    }

    @PatchMapping("/{id}/read")
    public ResponseEntity<NotificationResponse> markAsRead(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ResponseEntity.ok(notificationService.markAsRead(principal.getUsername(), id));
    }

    @PatchMapping("/read-all")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> markAllAsRead(
            @AuthenticationPrincipal UserPrincipal principal) {
        int updated = notificationService.markAllAsRead(principal.getUsername());
        return ResponseEntity.ok(
                ApiResponse.ok("All notifications marked as read.", Map.of("updatedCount", updated)));
    }

    @DeleteMapping("/read")
    public ResponseEntity<ApiResponse<Map<String, Integer>>> clearReadNotifications(
            @AuthenticationPrincipal UserPrincipal principal) {
        int deleted = notificationService.clearReadNotifications(principal.getUsername());
        return ResponseEntity.ok(
                ApiResponse.ok("Read notifications cleared.", Map.of("deletedCount", deleted)));
    }
}
