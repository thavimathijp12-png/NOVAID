package com.novaid.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.novaid.dto.ChangePasswordRequest;
import com.novaid.dto.LoginRequest;
import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.repository.UserRepository;
import com.novaid.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserSecurityFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Test
    void authenticatedPasswordRotationInvalidatesOldSecretAndRejectsWeakPasswords() throws Exception {
        User user = new User();
        user.setFullName("Security Test User");
        user.setEmail("pwd.rotation@novaid.io");
        user.setPassword(passwordEncoder.encode("Initial@1234"));
        user.setRole(Role.USER);
        user.setActive(true);
        user = userRepository.save(user);

        String jwt = jwtService.generateToken(user);

        // Unauthenticated call returns 401
        mockMvc.perform(put("/api/users/me/password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ChangePasswordRequest("Initial@1234", "Rotated@5678"))))
                .andExpect(status().isUnauthorized());

        // Weak password fails Bean Validation with field error map
        mockMvc.perform(put("/api/users/me/password")
                        .header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ChangePasswordRequest("Initial@1234", "weak"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.newPassword").exists());

        // Wrong current password rejected
        mockMvc.perform(put("/api/users/me/password")
                        .header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ChangePasswordRequest("Wrong@1234", "Rotated@5678"))))
                .andExpect(status().isBadRequest());

        // Valid rotation succeeds
        mockMvc.perform(put("/api/users/me/password")
                        .header("Authorization", "Bearer " + jwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ChangePasswordRequest("Initial@1234", "Rotated@5678"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // Old password fails login, new password succeeds
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("pwd.rotation@novaid.io", "Initial@1234"))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("pwd.rotation@novaid.io", "Rotated@5678"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }
}
