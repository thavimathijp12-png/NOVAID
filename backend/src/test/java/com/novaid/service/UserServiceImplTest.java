package com.novaid.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.novaid.dto.ChangePasswordRequest;
import com.novaid.dto.UpdateProfileRequest;
import com.novaid.dto.UserResponse;
import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.exception.BadRequestException;
import com.novaid.exception.ResourceNotFoundException;
import com.novaid.repository.UserRepository;
import com.novaid.service.impl.UserServiceImpl;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class UserServiceImplTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private ActivityLogService activityLogService;
    private UserServiceImpl userService;
    private User user;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = new BCryptPasswordEncoder(4);
        activityLogService = mock(ActivityLogService.class);
        userService = new UserServiceImpl(userRepository, passwordEncoder, activityLogService);

        user = new User();
        user.setFullName("Alex Mercer");
        user.setEmail("alex@novaid.io");
        user.setPassword(passwordEncoder.encode("User@1234"));
        user.setRole(Role.USER);
        user.setActive(true);
    }

    @Test
    void updateProfileUpdatesNamePhoneAndCity() {
        when(userRepository.findByEmailIgnoreCase("alex@novaid.io")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse updated = userService.updateProfile(
                "alex@novaid.io",
                new UpdateProfileRequest("  Alex Updated ", " +1 555 0123 ", "  Austin, TX "));

        assertThat(updated.fullName()).isEqualTo("Alex Updated");
        assertThat(updated.phone()).isEqualTo("+1 555 0123");
        assertThat(updated.city()).isEqualTo("Austin, TX");
        assertThat(updated.role()).isEqualTo("ROLE_USER");
        assertThat(updated.emailNotifications()).isTrue();
        assertThat(updated.recoveryAlerts()).isTrue();
        assertThat(updated.privacyMaskContact()).isTrue();

        UserResponse prefsUpdated = userService.updateProfile(
                "alex@novaid.io",
                new UpdateProfileRequest("Alex Updated", "+1 555 0123", "Austin, TX", false, true, false));
        assertThat(prefsUpdated.emailNotifications()).isFalse();
        assertThat(prefsUpdated.recoveryAlerts()).isTrue();
        assertThat(prefsUpdated.privacyMaskContact()).isFalse();

        // Omitting preferences in subsequent profile edit preserves prior values
        UserResponse partialUpdate = userService.updateProfile(
                "alex@novaid.io",
                new UpdateProfileRequest("Alex Final", "+1 555 0123", "Seattle, WA"));
        assertThat(partialUpdate.emailNotifications()).isFalse();
        assertThat(partialUpdate.recoveryAlerts()).isTrue();
        assertThat(partialUpdate.privacyMaskContact()).isFalse();
    }

    @Test
    void changePasswordRejectsIncorrectCurrentPassword() {
        when(userRepository.findByEmailIgnoreCase("alex@novaid.io")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> userService.changePassword(
                "alex@novaid.io",
                new ChangePasswordRequest("Wrong@1234", "NewPass@5678")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Current password is incorrect");
    }

    @Test
    void changePasswordRejectsIdenticalNewPassword() {
        when(userRepository.findByEmailIgnoreCase("alex@novaid.io")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> userService.changePassword(
                "alex@novaid.io",
                new ChangePasswordRequest("User@1234", "User@1234")))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("different from current password");
    }

    @Test
    void changePasswordHashesNewPasswordWithBcrypt() {
        when(userRepository.findByEmailIgnoreCase("alex@novaid.io")).thenReturn(Optional.of(user));

        userService.changePassword(
                "alex@novaid.io",
                new ChangePasswordRequest("User@1234", "StrongPass@99"));

        verify(userRepository).save(user);
        assertThat(passwordEncoder.matches("StrongPass@99", user.getPassword())).isTrue();
    }

    @Test
    void getCurrentUserNormalizesEmailAndBlankOptionalProfileFieldsConvertToNull() {
        when(userRepository.findByEmailIgnoreCase("alex@novaid.io")).thenReturn(Optional.of(user));
        when(userRepository.findByEmailIgnoreCase("missing@novaid.io")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        UserResponse current = userService.getCurrentUser("  ALEX@novaid.io ");
        assertThat(current.email()).isEqualTo("alex@novaid.io");

        UserResponse cleared = userService.updateProfile(
                "alex@novaid.io",
                new UpdateProfileRequest("Alex Mercer", "   ", ""));
        assertThat(cleared.phone()).isNull();
        assertThat(cleared.city()).isNull();

        assertThatThrownBy(() -> userService.getCurrentUser("missing@novaid.io"))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
