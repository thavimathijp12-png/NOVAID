package com.novaid.service.impl;

import com.novaid.dto.ChangePasswordRequest;
import com.novaid.dto.UpdateProfileRequest;
import com.novaid.dto.UserResponse;
import com.novaid.entity.User;
import com.novaid.exception.BadRequestException;
import com.novaid.exception.ResourceNotFoundException;
import com.novaid.repository.UserRepository;
import com.novaid.service.ActivityLogService;
import com.novaid.service.UserService;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserServiceImpl implements UserService {

    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final ActivityLogService activityLogService;

    public UserServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            ActivityLogService activityLogService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.activityLogService = activityLogService;
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String email) {
        return UserResponse.from(loadUser(email));
    }

    @Override
    @Transactional
    public UserResponse updateProfile(String email, UpdateProfileRequest request) {
        User user = loadUser(email);
        user.setFullName(request.fullName().trim());
        user.setPhone(trimToNull(request.phone()));
        user.setCity(trimToNull(request.city()));
        if (request.emailNotifications() != null) {
            user.setEmailNotifications(request.emailNotifications());
        }
        if (request.recoveryAlerts() != null) {
            user.setRecoveryAlerts(request.recoveryAlerts());
        }
        if (request.privacyMaskContact() != null) {
            user.setPrivacyMaskContact(request.privacyMaskContact());
        }

        User saved = userRepository.save(user);
        activityLogService.record(
                saved.getEmail(),
                saved.getId(),
                "PROFILE_UPDATED",
                saved.getEmail(),
                "Account profile details updated.");
        log.info("Updated profile for user id={}", saved.getId());
        return UserResponse.from(saved);
    }

    @Override
    @Transactional
    public void changePassword(String email, ChangePasswordRequest request) {
        User user = loadUser(email);

        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new BadRequestException("Current password is incorrect.");
        }

        if (request.currentPassword().equals(request.newPassword())) {
            throw new BadRequestException("New password must be different from current password.");
        }

        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        activityLogService.record(
                user.getEmail(),
                user.getId(),
                "PASSWORD_CHANGED",
                user.getEmail(),
                "Account password updated.");
        log.info("Changed password for user id={}", user.getId());
    }

    private User loadUser(String email) {
        String normalized = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        return userRepository.findByEmailIgnoreCase(normalized)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found."));
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
