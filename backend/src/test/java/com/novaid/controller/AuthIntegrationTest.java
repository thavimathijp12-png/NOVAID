package com.novaid.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.novaid.dto.LoginRequest;
import com.novaid.dto.RegisterRequest;
import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.repository.UserRepository;
import com.novaid.security.JwtProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtProperties jwtProperties;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
    }

    @Test
    void registerCreatesUserWithBcryptHashAndUserRoleOnly() throws Exception {
        String payload = """
                {
                  "fullName": "Alex Mercer",
                  "email": "alex@novaid.io",
                  "password": "User@1234",
                  "phone": "+1 415 555 0194",
                  "city": "San Francisco",
                  "role": "ADMIN"
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.email").value("alex@novaid.io"))
                .andExpect(jsonPath("$.user.phone").value("+1 415 555 0194"))
                .andExpect(jsonPath("$.user.city").value("San Francisco"))
                .andExpect(jsonPath("$.user.role").value("ROLE_USER"))
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andReturn();

        User persisted = userRepository.findByEmailIgnoreCase("alex@novaid.io").orElseThrow();
        assertThat(persisted.getRole()).isEqualTo(Role.USER);
        assertThat(persisted.getPhone()).isEqualTo("+1 415 555 0194");
        assertThat(persisted.getCity()).isEqualTo("San Francisco");
        assertThat(persisted.getPassword()).startsWith("$2");
        assertThat(passwordEncoder.matches("User@1234", persisted.getPassword())).isTrue();
        assertThat(result.getResponse().getContentAsString()).doesNotContain(persisted.getPassword());
    }

    @Test
    void registerRejectsDuplicateEmailAndInvalidInputs() throws Exception {
        RegisterRequest req = new RegisterRequest(
                "Alex Mercer", "alex@novaid.io", "User@1234", null, null);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        RegisterRequest invalid = new RegisterRequest("A", "bad-email", "weak", null, null);
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.fullName").exists())
                .andExpect(jsonPath("$.validationErrors.email").exists())
                .andExpect(jsonPath("$.validationErrors.password").exists());
    }

    @Test
    void loginSucceedsWithValidCredentialsAndRejectsInvalidPassword() throws Exception {
        RegisterRequest reg = new RegisterRequest(
                "Alex Mercer", "alex@novaid.io", "User@1234", null, null);
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated());

        LoginRequest validLogin = new LoginRequest("alex@novaid.io", "User@1234");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validLogin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("alex@novaid.io"))
                .andExpect(jsonPath("$.user.password").doesNotExist());

        LoginRequest wrongPassword = new LoginRequest("alex@novaid.io", "Wrong@999");
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(wrongPassword)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void protectedEndpointsEnforceJwtValidityAndUserVsAdminRoles() throws Exception {
        // Create standard USER via registration
        RegisterRequest userReg = new RegisterRequest(
                "Alex Mercer", "alex@novaid.io", "User@1234", null, null);
        MvcResult userRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(userReg)))
                .andExpect(status().isCreated())
                .andReturn();
        String userToken = objectMapper.readTree(userRes.getResponse().getContentAsString())
                .get("token").asText();

        // Create ADMIN directly in repository (never via public registration)
        User admin = new User();
        admin.setFullName("Elena Vance");
        admin.setEmail("admin@novaid.io");
        admin.setPassword(passwordEncoder.encode("Admin@1234"));
        admin.setRole(Role.ADMIN);
        admin.setActive(true);
        userRepository.save(admin);

        MvcResult adminLoginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("admin@novaid.io", "Admin@1234"))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode adminJson = objectMapper.readTree(adminLoginRes.getResponse().getContentAsString());
        String adminToken = adminJson.get("token").asText();
        assertThat(adminJson.get("user").get("role").asText()).isEqualTo("ROLE_ADMIN");

        // Unauthenticated -> 401
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());

        // Expired JWT -> 401
        String expiredToken = Jwts.builder()
                .subject("alex@novaid.io")
                .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8)))
                .compact();
        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("JWT token has expired."));

        // Invalid JWT -> 401
        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid JWT token."));

        // Valid USER token accesses /api/users/me -> 200, blocked from /api/admin/status -> 403
        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alex@novaid.io"))
                .andExpect(jsonPath("$.role").value("ROLE_USER"))
                .andExpect(jsonPath("$.password").doesNotExist());

        mockMvc.perform(get("/api/admin/status")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        // Valid ADMIN token accesses /api/admin/status -> 200
        mockMvc.perform(get("/api/admin/status")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.role").value("ROLE_ADMIN"));
    }

    @Test
    void updateProfileUpdatesAllowedFieldsAndBlocksRoleOrEmailModification() throws Exception {
        RegisterRequest reg = new RegisterRequest(
                "Alex Mercer", "alex@novaid.io", "User@1234", "+1 415 555 0194", "San Francisco");
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated())
                .andReturn();
        String token = objectMapper.readTree(regRes.getResponse().getContentAsString())
                .get("token").asText();

        String updatePayload = """
                {
                  "fullName": "Alex J. Mercer",
                  "phone": "+1 206 555 0111",
                  "city": "Seattle, WA",
                  "email": "hacked@novaid.io",
                  "role": "ADMIN",
                  "active": false
                }
                """;

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Alex J. Mercer"))
                .andExpect(jsonPath("$.phone").value("+1 206 555 0111"))
                .andExpect(jsonPath("$.city").value("Seattle, WA"))
                .andExpect(jsonPath("$.email").value("alex@novaid.io"))
                .andExpect(jsonPath("$.role").value("ROLE_USER"))
                .andExpect(jsonPath("$.active").value(true));

        User persisted = userRepository.findByEmailIgnoreCase("alex@novaid.io").orElseThrow();
        assertThat(persisted.getFullName()).isEqualTo("Alex J. Mercer");
        assertThat(persisted.getPhone()).isEqualTo("+1 206 555 0111");
        assertThat(persisted.getCity()).isEqualTo("Seattle, WA");
        assertThat(persisted.getRole()).isEqualTo(Role.USER);
        assertThat(persisted.isActive()).isTrue();
    }

    @Test
    void changePasswordVerifiesCurrentPasswordAndHashesNewPassword() throws Exception {
        RegisterRequest reg = new RegisterRequest(
                "Alex Mercer", "alex@novaid.io", "User@1234", null, null);
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated())
                .andReturn();
        String token = objectMapper.readTree(regRes.getResponse().getContentAsString())
                .get("token").asText();

        String wrongCurrentPayload = """
                {
                  "currentPassword": "WrongPassword1",
                  "newPassword": "NewUser@5678"
                }
                """;
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/users/me/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(wrongCurrentPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Current password is incorrect."));

        String validPayload = """
                {
                  "currentPassword": "User@1234",
                  "newPassword": "NewUser@5678"
                }
                """;
        MvcResult changeRes = mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put("/api/users/me/password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();

        assertThat(changeRes.getResponse().getContentAsString()).doesNotContain("NewUser@5678");
        assertThat(changeRes.getResponse().getContentAsString()).doesNotContain("$2");

        // Old password must fail login, new password must succeed
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("alex@novaid.io", "User@1234"))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("alex@novaid.io", "NewUser@5678"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }
}
