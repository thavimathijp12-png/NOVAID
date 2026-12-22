package com.novaid.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.novaid.dto.LoginRequest;
import com.novaid.dto.RegisterRequest;
import com.novaid.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.auth.login-window-minutes=5",
        "app.auth.max-failed-login-attempts-per-ip=3",
        "app.auth.register-window-minutes=15",
        "app.auth.max-register-attempts-per-ip=2",
        "app.auth.trust-forwarded-headers=false"
})
class AuthSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void cleanDb() {
        userRepository.deleteAll();
    }

    @Test
    void enforcesSecurityHeadersAndIpBasedRateLimitingWithoutSpoofBypass() throws Exception {
        // Security headers applied on public and error responses
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"));

        // Register user from distinct IP 198.51.100.20 (limit = 2 per window)
        RegisterRequest reg1 = new RegisterRequest("Alex Mercer", "alex1@novaid.io", "User@1234", null, null);
        RegisterRequest reg2 = new RegisterRequest("Alex Two", "alex2@novaid.io", "User@1234", null, null);
        RegisterRequest reg3 = new RegisterRequest("Alex Three", "alex3@novaid.io", "User@1234", null, null);

        mockMvc.perform(post("/api/auth/register")
                        .with(req -> { req.setRemoteAddr("198.51.100.20"); return req; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg1)))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/auth/register")
                        .with(req -> { req.setRemoteAddr("198.51.100.20"); return req; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg2)))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/auth/register")
                        .with(req -> { req.setRemoteAddr("198.51.100.20"); return req; })
                        .header("X-Forwarded-For", "10.99.99.99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg3)))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429));

        // Login failures from 198.51.100.30 allow 2 failures -> valid login resets counter -> then 3 failures trigger 429
        LoginRequest badLogin = new LoginRequest("alex1@novaid.io", "WrongPass1");
        LoginRequest goodLogin = new LoginRequest("alex1@novaid.io", "User@1234");

        for (int i = 0; i < 2; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .with(req -> { req.setRemoteAddr("198.51.100.30"); return req; })
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(badLogin)))
                    .andExpect(status().isUnauthorized());
        }

        // Valid login succeeds and clears previous failed counter
        mockMvc.perform(post("/api/auth/login")
                        .with(req -> { req.setRemoteAddr("198.51.100.30"); return req; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(goodLogin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        // Now 3 consecutive failed logins block 198.51.100.30 (even with spoofed X-Forwarded-For)
        for (int i = 0; i < 3; i++) {
            final int attempt = i;
            mockMvc.perform(post("/api/auth/login")
                            .with(req -> { req.setRemoteAddr("198.51.100.30"); return req; })
                            .header("X-Forwarded-For", "203.0.113." + (50 + attempt))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(badLogin)))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/auth/login")
                        .with(req -> { req.setRemoteAddr("198.51.100.30"); return req; })
                        .header("X-Forwarded-For", "203.0.113.99")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badLogin)))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429));

        // Legitimate user on another IP (198.51.100.31) logs in unaffected
        mockMvc.perform(post("/api/auth/login")
                        .with(req -> { req.setRemoteAddr("198.51.100.31"); return req; })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(goodLogin)))
                .andExpect(status().isOk());
    }
}
