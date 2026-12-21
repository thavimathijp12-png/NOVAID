package com.novaid.dto;

import com.novaid.entity.User;
import java.time.Instant;

public record AdminUserSummaryResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        String city,
        String role,
        String status,
        boolean active,
        long itemCount,
        Instant createdAt,
        Instant updatedAt
) {
    public static AdminUserSummaryResponse from(User user, long itemCount) {
        return new AdminUserSummaryResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getCity(),
                "ROLE_" + user.getRole().name(),
                user.isActive() ? "ACTIVE" : "SUSPENDED",
                user.isActive(),
                itemCount,
                user.getCreatedAt(),
                user.getUpdatedAt());
    }
}
