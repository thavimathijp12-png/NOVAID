package com.novaid.dto;

import com.novaid.entity.User;
import java.time.Instant;

public record UserResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        String city,
        String role,
        boolean active,
        String status,
        boolean emailNotifications,
        boolean recoveryAlerts,
        boolean privacyMaskContact,
        Instant createdAt,
        Instant updatedAt
) {
    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getCity(),
                "ROLE_" + user.getRole().name(),
                user.isActive(),
                user.isActive() ? "ACTIVE" : "SUSPENDED",
                user.isEmailNotifications(),
                user.isRecoveryAlerts(),
                user.isPrivacyMaskContact(),
                user.getCreatedAt(),
                user.getUpdatedAt());
    }
}
