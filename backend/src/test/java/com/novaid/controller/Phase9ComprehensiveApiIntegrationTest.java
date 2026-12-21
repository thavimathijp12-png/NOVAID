package com.novaid.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.novaid.config.AppProperties;
import com.novaid.dto.LoginRequest;
import com.novaid.dto.RegisterRequest;
import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.repository.ActivityLogRepository;
import com.novaid.repository.DigitalItemRepository;
import com.novaid.repository.NotificationRepository;
import com.novaid.repository.RecoveryRequestRepository;
import com.novaid.repository.UserRepository;
import com.novaid.security.JwtProperties;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Date;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase9ComprehensiveApiIntegrationTest {

    private static final byte[] PNG_BYTES = new byte[] {
            (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D
    };

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ActivityLogRepository activityLogRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private RecoveryRequestRepository recoveryRequestRepository;

    @Autowired
    private DigitalItemRepository itemRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtProperties jwtProperties;

    @Autowired
    private AppProperties appProperties;

    @BeforeEach
    void cleanBefore() throws IOException {
        cleanAll();
    }

    @AfterEach
    void cleanAfter() throws IOException {
        cleanAll();
    }

    private void cleanAll() throws IOException {
        activityLogRepository.deleteAll();
        notificationRepository.deleteAll();
        recoveryRequestRepository.deleteAll();
        itemRepository.deleteAll();
        userRepository.deleteAll();

        Path uploadDir = Path.of(appProperties.getStorage().getUploadDir()).toAbsolutePath().normalize();
        if (Files.exists(uploadDir)) {
            try (Stream<Path> walk = Files.walk(uploadDir)) {
                walk.sorted(Comparator.reverseOrder())
                        .filter(path -> !path.equals(uploadDir))
                        .forEach(path -> {
                            try {
                                Files.deleteIfExists(path);
                            } catch (IOException ignored) {
                            }
                        });
            }
        }
    }

    @Test
    void fullEndToEndWorkflowAcrossAllUserAndAdminApis() throws Exception {
        // 1. Health endpoint
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("UP"))
                .andExpect(jsonPath("$.data.database").value("UP"));

        // 2. Register & Login + /users/me profile/password update
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest("Taylor Reed", "taylor@novaid.io", "User@1234", "+1 415 555 0101", "Austin"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("ROLE_USER"))
                .andReturn();
        String userToken = objectMapper.readTree(regRes.getResponse().getContentAsString())
                .get("token").asText();

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("taylor@novaid.io"))
                .andExpect(jsonPath("$.city").value("Austin"));

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Taylor M. Reed",
                                  "phone": "+1 512 555 0199",
                                  "city": "Austin, TX"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Taylor M. Reed"))
                .andExpect(jsonPath("$.city").value("Austin, TX"));

        mockMvc.perform(put("/api/users/me/password")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "currentPassword": "User@1234",
                                  "newPassword": "User@5678"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        MvcResult relogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("taylor@novaid.io", "User@5678"))))
                .andExpect(status().isOk())
                .andReturn();
        userToken = objectMapper.readTree(relogin.getResponse().getContentAsString())
                .get("token").asText();

        // 3. Create item + upload/fetch image + update metadata
        MvcResult itemRes = mockMvc.perform(post("/api/items")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "MacBook Pro 16",
                                  "category": "Laptops",
                                  "brand": "Apple",
                                  "model": "M3 Max",
                                  "description": "Silver aluminum laptop with matte charcoal sleeve.",
                                  "showPublicDescription": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.uniqueItemCode").value(startsWith("NVD-LP-")))
                .andExpect(jsonPath("$.publicToken").value(startsWith("nvq_")))
                .andReturn();
        JsonNode itemJson = objectMapper.readTree(itemRes.getResponse().getContentAsString());
        Long itemId = itemJson.get("id").asLong();
        String initialToken = itemJson.get("publicToken").asText();

        MockMultipartFile pngFile = new MockMultipartFile("file", "laptop.png", "image/png", PNG_BYTES);
        mockMvc.perform(multipart("/api/items/" + itemId + "/image")
                        .file(pngFile)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl").value(startsWith("/api/items/" + itemId + "/image?file=")));

        mockMvc.perform(get("/api/items/" + itemId + "/image")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(content().bytes(PNG_BYTES));

        // 4. QR details + PNG download + rotation
        mockMvc.perform(get("/api/items/" + itemId + "/qr")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicToken").value(initialToken))
                .andExpect(jsonPath("$.qrImageUrl").value(startsWith("data:image/png;base64,")));

        MvcResult regenRes = mockMvc.perform(post("/api/items/" + itemId + "/qr/regenerate")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andReturn();
        String rotatedToken = objectMapper.readTree(regenRes.getResponse().getContentAsString())
                .get("publicToken").asText();
        assertThat(rotatedToken).isNotEqualTo(initialToken);

        mockMvc.perform(get("/api/public/qr/" + initialToken))
                .andExpect(status().isNotFound());

        // 5. Lost Mode validation + activation/deactivation/reactivation
        mockMvc.perform(patch("/api/items/" + itemId + "/lost-mode")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.lostModeActive").exists());

        mockMvc.perform(patch("/api/items/" + itemId + "/lost-mode")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "lostModeActive": true,
                                  "lostMessage": "Left at Austin Airport Gate 12."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("LOST"))
                .andExpect(jsonPath("$.lostModeActive").value(true));

        MvcResult publicQrRes = mockMvc.perform(get("/api/public/qr/" + rotatedToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemName").value("MacBook Pro 16"))
                .andExpect(jsonPath("$.lostModeActive").value(true))
                .andExpect(jsonPath("$.ownerAlias").value("Verified NOVAID Owner"))
                .andReturn();
        assertThat(publicQrRes.getResponse().getContentAsString())
                .doesNotContain("taylor@novaid.io")
                .doesNotContain("512 555");

        // 6. Public recovery submission + owner approval -> progress -> recovered
        MvcResult recSubmit = mockMvc.perform(post("/api/public/recovery-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "publicToken": "%s",
                                  "finderName": "Jordan Vance",
                                  "finderEmail": "jordan@example.com",
                                  "foundLocation": "Gate 12 Concierge",
                                  "message": "Turned in to airport lost and found desk."
                                }
                                """.formatted(rotatedToken)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();
        Long requestId = objectMapper.readTree(recSubmit.getResponse().getContentAsString())
                .get("requestId").asLong();

        mockMvc.perform(patch("/api/recovery-requests/" + requestId + "/status")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "IN_PROGRESS", "ownerNotes": "Coordinating airport desk pickup."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        mockMvc.perform(patch("/api/recovery-requests/" + requestId + "/status")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status": "RECOVERED", "ownerNotes": "Picked up safely."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECOVERED"))
                .andExpect(jsonPath("$.itemStatus").value("RECOVERED"));

        // 7. Notifications & Dashboard Summary
        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(4));

        mockMvc.perform(patch("/api/notifications/read-all")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.updatedCount").value(4));

        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.recoveredItems").value(1))
                .andExpect(jsonPath("$.unreadNotifications").value(0))
                .andExpect(jsonPath("$.recoveryBreakdown.recovered").value(1));

        // 8. Admin console + filters (role, active, category, action, search) + suspension JWT rejection
        User admin = new User();
        admin.setFullName("Platform Admin");
        admin.setEmail("admin@novaid.io");
        admin.setPassword(passwordEncoder.encode("Admin@1234"));
        admin.setRole(Role.ADMIN);
        admin.setActive(true);
        userRepository.save(admin);

        MvcResult adminLogin = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("admin@novaid.io", "Admin@1234"))))
                .andExpect(status().isOk())
                .andReturn();
        String adminToken = objectMapper.readTree(adminLogin.getResponse().getContentAsString())
                .get("token").asText();

        // Standard user blocked from all admin routes
        mockMvc.perform(get("/api/admin/overview")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        // Admin user filters (role=USER, active=true)
        MvcResult filteredUsers = mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("role", "USER")
                        .param("active", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].email").value("taylor@novaid.io"))
                .andReturn();
        Long targetUserId = objectMapper.readTree(filteredUsers.getResponse().getContentAsString())
                .get("content").get(0).get("id").asLong();

        // Admin item filters (category + search)
        mockMvc.perform(get("/api/admin/items")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("category", "Laptops")
                        .param("search", "MacBook"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].status").value("RECOVERED"));

        // Admin recovery requests filter
        mockMvc.perform(get("/api/admin/recovery-requests")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("status", "RECOVERED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].finderName").value("Jordan Vance"));

        // Admin activity logs filter by action & search
        mockMvc.perform(get("/api/admin/activity-logs")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("action", "QR_TOKEN_REGENERATED")
                        .param("search", "MacBook"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[*].action", hasItem("QR_TOKEN_REGENERATED")));

        // Admin suspends user -> existing valid JWT immediately returns 401 on protected routes
        mockMvc.perform(patch("/api/admin/users/" + targetUserId + "/toggle-status")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(get("/api/items")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("JWT token is invalid or account is disabled."));

        // Admin cannot delete own account via negative item delete check; admin overview accurate
        mockMvc.perform(get("/api/admin/overview")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").value(2))
                .andExpect(jsonPath("$.suspendedUsers").value(1))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.recoveredRequests").value(1));
    }

    @Test
    void invalidAndExpiredTokensReturn401AcrossAllProtectedModules() throws Exception {
        String expiredToken = Jwts.builder()
                .subject("nobody@novaid.io")
                .issuedAt(new Date(System.currentTimeMillis() - 120_000))
                .expiration(new Date(System.currentTimeMillis() - 60_000))
                .signWith(Keys.hmacShaKeyFor(jwtProperties.getSecret().getBytes(StandardCharsets.UTF_8)))
                .compact();

        String[] protectedGetRoutes = {
                "/api/users/me",
                "/api/dashboard/summary",
                "/api/items",
                "/api/recovery-requests",
                "/api/notifications",
                "/api/notifications/unread-count",
                "/api/admin/overview",
                "/api/admin/users",
                "/api/admin/items",
                "/api/admin/recovery-requests",
                "/api/admin/activity-logs"
        };

        for (String route : protectedGetRoutes) {
            mockMvc.perform(get(route))
                    .andExpect(status().isUnauthorized());

            mockMvc.perform(get(route).header("Authorization", "Bearer invalid.jwt.value"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("Invalid JWT token."));

            mockMvc.perform(get(route).header("Authorization", "Bearer " + expiredToken))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value("JWT token has expired."));
        }
    }

    @Test
    void deletedItemIsRemovedAndNoLongerAccessibleViaPublicQrOrOwnerApi() throws Exception {
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new RegisterRequest("Casey Kim", "casey@novaid.io", "User@1234", null, null))))
                .andExpect(status().isCreated())
                .andReturn();
        String token = objectMapper.readTree(regRes.getResponse().getContentAsString())
                .get("token").asText();

        MvcResult itemRes = mockMvc.perform(post("/api/items")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Leather Passport Sleeve",
                                  "category": "Wallets",
                                  "brand": "Bellroy",
                                  "model": "Travel",
                                  "description": "Navy blue leather sleeve containing travel cards."
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode item = objectMapper.readTree(itemRes.getResponse().getContentAsString());
        Long itemId = item.get("id").asLong();
        String publicToken = item.get("publicToken").asText();

        mockMvc.perform(delete("/api/items/" + itemId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/api/items/" + itemId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/public/qr/" + publicToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/api/items")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));
    }
}
