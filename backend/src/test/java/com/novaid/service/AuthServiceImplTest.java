package com.novaid.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.novaid.dto.AuthResponse;
import com.novaid.dto.LoginRequest;
import com.novaid.dto.RegisterRequest;
import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.exception.DuplicateResourceException;
import com.novaid.exception.InvalidCredentialsException;
import com.novaid.exception.UnauthorizedOperationException;
import com.novaid.repository.UserRepository;
import com.novaid.security.JwtProperties;
import com.novaid.security.JwtService;
import com.novaid.service.impl.AuthServiceImpl;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceImplTest {

    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private ActivityLogService activityLogService;
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        passwordEncoder = new BCryptPasswordEncoder(4);
        JwtProperties props = new JwtProperties();
        props.setSecret("test-only-signing-key-placeholder-not-used-in-prod-256bit");
        props.setExpirationMs(3600000L);
        jwtService = new JwtService(props);
        activityLogService = mock(ActivityLogService.class);
        authService = new AuthServiceImpl(userRepository, passwordEncoder, jwtService, activityLogService);
    }

    @Test
    void registerHashesPasswordAssignsUserRoleAndReturnsToken() {
        when(userRepository.existsByEmailIgnoreCase("alex@novaid.io")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        RegisterRequest req = new RegisterRequest(
                "Alex Mercer",
                "Alex@Novaid.io",
                "User@1234",
                "+1 415 555 0194",
                "San Francisco");

        AuthResponse response = authService.register(req);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();

        assertThat(saved.getEmail()).isEqualTo("alex@novaid.io");
        assertThat(saved.getRole()).isEqualTo(Role.USER);
        assertThat(saved.getPassword()).isNotEqualTo("User@1234");
        assertThat(passwordEncoder.matches("User@1234", saved.getPassword())).isTrue();

        assertThat(response.token()).isNotBlank();
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.user().role()).isEqualTo("ROLE_USER");
    }

    @Test
    void registerRejectsDuplicateEmail() {
        when(userRepository.existsByEmailIgnoreCase("alex@novaid.io")).thenReturn(true);

        RegisterRequest req = new RegisterRequest(
                "Alex Mercer", "alex@novaid.io", "User@1234", null, null);

        assertThatThrownBy(() -> authService.register(req))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void loginRejectsWrongPassword() {
        User existing = new User();
        existing.setEmail("alex@novaid.io");
        existing.setPassword(passwordEncoder.encode("User@1234"));
        existing.setRole(Role.USER);
        existing.setActive(true);

        when(userRepository.findByEmailIgnoreCase("alex@novaid.io"))
                .thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> authService.login(new LoginRequest("alex@novaid.io", "Wrong@123")))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void loginRejectsSuspendedUser() {
        User suspended = new User();
        suspended.setEmail("suspended@novaid.io");
        suspended.setPassword(passwordEncoder.encode("User@1234"));
        suspended.setRole(Role.USER);
        suspended.setActive(false);

        when(userRepository.findByEmailIgnoreCase("suspended@novaid.io"))
                .thenReturn(Optional.of(suspended));

        assertThatThrownBy(() -> authService.login(new LoginRequest("suspended@novaid.io", "User@1234")))
                .isInstanceOf(UnauthorizedOperationException.class);
    }

    @Test
    void loginNormalizesEmailAndThrowsGenericErrorForUnknownAccount() {
        User existing = new User();
        existing.setFullName("Alex Mercer");
        existing.setEmail("alex@novaid.io");
        existing.setPassword(passwordEncoder.encode("User@1234"));
        existing.setRole(Role.USER);
        existing.setActive(true);

        when(userRepository.findByEmailIgnoreCase("alex@novaid.io")).thenReturn(Optional.of(existing));
        when(userRepository.findByEmailIgnoreCase("nobody@novaid.io")).thenReturn(Optional.empty());

        AuthResponse response = authService.login(new LoginRequest("  ALEX@Novaid.io ", "User@1234"));
        assertThat(response.token()).isNotBlank();
        assertThat(response.user().email()).isEqualTo("alex@novaid.io");

        assertThatThrownBy(() -> authService.login(new LoginRequest("nobody@novaid.io", "User@1234")))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid email or password.");
    }
}
