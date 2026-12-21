package com.novaid.service.impl;

import com.novaid.dto.AuthResponse;
import com.novaid.dto.LoginRequest;
import com.novaid.dto.RegisterRequest;
import com.novaid.dto.UserResponse;
import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.exception.DuplicateResourceException;
import com.novaid.exception.InvalidCredentialsException;
import com.novaid.exception.ResourceNotFoundException;
import com.novaid.exception.UnauthorizedOperationException;
import com.novaid.repository.UserRepository;
import com.novaid.security.JwtService;
import com.novaid.service.ActivityLogService;
import com.novaid.service.AuthService;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthServiceImpl implements AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthServiceImpl.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final ActivityLogService activityLogService;

    public AuthServiceImpl(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            ActivityLogService activityLogService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.activityLogService = activityLogService;
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.email());

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An account with this email already exists.");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setPhone(trimToNull(request.phone()));
        user.setCity(trimToNull(request.city()));
        // Public registration always assigns standard USER role, never ADMIN.
        user.setRole(Role.USER);
        user.setActive(true);

        User saved = userRepository.save(user);
        activityLogService.record(
                saved.getEmail(),
                saved.getId(),
                "USER_REGISTERED",
                saved.getEmail(),
                "New NOVAID account registered.");
        log.info("Registered new NOVAID user id={} role={}", saved.getId(), saved.getRole());

        String token = jwtService.generateToken(saved);
        return AuthResponse.bearer(token, jwtService.getExpirationMs(), UserResponse.from(saved));
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.email());

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new InvalidCredentialsException("Invalid email or password."));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new InvalidCredentialsException("Invalid email or password.");
        }

        if (!user.isActive()) {
            throw new UnauthorizedOperationException(
                    "This account has been suspended. Contact an administrator.");
        }

        activityLogService.record(
                user.getEmail(),
                user.getId(),
                "USER_LOGIN",
                user.getEmail(),
                "Authenticated session started.");
        log.info("Authenticated NOVAID user id={} role={}", user.getId(), user.getRole());

        String token = jwtService.generateToken(user);
        return AuthResponse.bearer(token, jwtService.getExpirationMs(), UserResponse.from(user));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getCurrentUser(String email) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(email))
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found."));
        return UserResponse.from(user);
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
