package com.novaid.controller;

import com.novaid.dto.AuthResponse;
import com.novaid.dto.LoginRequest;
import com.novaid.dto.RegisterRequest;
import com.novaid.exception.InvalidCredentialsException;
import com.novaid.exception.UnauthorizedOperationException;
import com.novaid.security.AuthRateLimiter;
import com.novaid.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthRateLimiter authRateLimiter;

    public AuthController(AuthService authService, AuthRateLimiter authRateLimiter) {
        this.authService = authService;
        this.authRateLimiter = authRateLimiter;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request,
            HttpServletRequest httpRequest) {
        String clientIp = authRateLimiter.resolveClientIp(httpRequest);
        authRateLimiter.checkAndRecordRegistration(clientIp);
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest) {
        String clientIp = authRateLimiter.resolveClientIp(httpRequest);
        authRateLimiter.assertLoginAllowed(clientIp);
        try {
            AuthResponse response = authService.login(request);
            authRateLimiter.recordLoginSuccess(clientIp);
            return ResponseEntity.ok(response);
        } catch (InvalidCredentialsException | UnauthorizedOperationException | AuthenticationException ex) {
            authRateLimiter.recordLoginFailure(clientIp);
            throw ex;
        }
    }
}
