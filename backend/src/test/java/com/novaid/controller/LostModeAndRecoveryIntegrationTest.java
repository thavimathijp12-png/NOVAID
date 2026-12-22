package com.novaid.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.novaid.dto.LoginRequest;
import com.novaid.dto.RegisterRequest;
import com.novaid.entity.DigitalItem;
import com.novaid.entity.ItemStatus;
import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.repository.ActivityLogRepository;
import com.novaid.repository.DigitalItemRepository;
import com.novaid.repository.NotificationRepository;
import com.novaid.repository.RecoveryRequestRepository;
import com.novaid.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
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
class LostModeAndRecoveryIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private RecoveryRequestRepository recoveryRequestRepository;

    @Autowired
    private DigitalItemRepository itemRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private ActivityLogRepository activityLogRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String userAToken;
    private String userBToken;
    private String adminToken;

    @BeforeEach
    void setUpUsers() throws Exception {
        activityLogRepository.deleteAll();
        notificationRepository.deleteAll();
        recoveryRequestRepository.deleteAll();
        itemRepository.deleteAll();
        userRepository.deleteAll();

        userAToken = registerAndGetToken("Alex Mercer", "alex@novaid.io", "User@1234", "+1 415 555 0194");
        userBToken = registerAndGetToken("Marcus Chen", "marcus@novaid.io", "User@1234", "+1 206 555 0148");

        User admin = new User();
        admin.setFullName("Elena Vance");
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
        adminToken = objectMapper.readTree(adminLogin.getResponse().getContentAsString())
                .get("token").asText();
    }

    @AfterEach
    void cleanDatabase() {
        activityLogRepository.deleteAll();
        notificationRepository.deleteAll();
        recoveryRequestRepository.deleteAll();
        itemRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void ownerCanActivateAndDeactivateLostModeAndPublicQrReflectsLostStatusSafely() throws Exception {
        CreatedItem item = createItem(userAToken, "MacBook Pro 14 M3", "Laptops");

        // Cross-user and admin cannot toggle Lost Mode
        String lostPayload = """
                {
                  "lostModeActive": true,
                  "lostAt": "2026-12-20T14:30:00Z",
                  "lostMessage": "Misplaced near Terminal 2 Gate B14. Leave at airport concierge."
                }
                """;
        mockMvc.perform(patch("/api/items/" + item.id() + "/lost-mode")
                        .header("Authorization", "Bearer " + userBToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(lostPayload))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/items/" + item.id() + "/lost-mode")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(lostPayload))
                .andExpect(status().isForbidden());

        // Owner activates Lost Mode
        mockMvc.perform(patch("/api/items/" + item.id() + "/lost-mode")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(lostPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("LOST"))
                .andExpect(jsonPath("$.lostModeActive").value(true))
                .andExpect(jsonPath("$.lostAt").value("2026-12-20T14:30:00Z"))
                .andExpect(jsonPath("$.lostMessage").value(
                        "Misplaced near Terminal 2 Gate B14. Leave at airport concierge."));

        // Public QR endpoint displays lost status safely without owner PII
        MvcResult publicLostRes = mockMvc.perform(get("/api/public/qr/" + item.publicToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("LOST"))
                .andExpect(jsonPath("$.lostModeActive").value(true))
                .andExpect(jsonPath("$.lostAt").value("2026-12-20T14:30:00Z"))
                .andExpect(jsonPath("$.lostMessage").value(
                        "Misplaced near Terminal 2 Gate B14. Leave at airport concierge."))
                .andExpect(jsonPath("$.ownerAlias").value("Verified NOVAID Owner"))
                .andReturn();
        assertThat(publicLostRes.getResponse().getContentAsString())
                .doesNotContain("alex@novaid.io")
                .doesNotContain("+1 415 555 0194")
                .doesNotContain("Alex Mercer");

        // Owner deactivates Lost Mode
        mockMvc.perform(patch("/api/items/" + item.id() + "/lost-mode")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "lostModeActive": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.lostModeActive").value(false))
                .andExpect(jsonPath("$.lostAt").isEmpty());

        mockMvc.perform(get("/api/public/qr/" + item.publicToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.lostModeActive").value(false))
                .andExpect(jsonPath("$.lostAt").doesNotExist())
                .andExpect(jsonPath("$.lostMessage").doesNotExist());
    }

    @Test
    void publicRecoverySubmissionValidatesInputsProtectsOwnerPiiAndEnforcesAntiSpamPolicy()
            throws Exception {
        CreatedItem item = createItem(userAToken, "Automatic Field Watch", "Watches");

        // Validation errors on invalid finder input
        mockMvc.perform(post("/api/public/recovery-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "publicToken": "%s",
                                  "finderName": "J",
                                  "finderEmail": "not-an-email",
                                  "message": "short"
                                }
                                """.formatted(item.publicToken())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.finderName").exists())
                .andExpect(jsonPath("$.validationErrors.finderEmail").exists())
                .andExpect(jsonPath("$.validationErrors.message").exists());

        // Unknown token -> 404
        mockMvc.perform(post("/api/public/recovery-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "publicToken": "nvq_000000000000000000000000",
                                  "finderName": "Jordan Reyes",
                                  "finderEmail": "jordan@example.com",
                                  "message": "Found your watch at Civic Center gym desk."
                                }
                                """))
                .andExpect(status().isNotFound());

        // Valid public submission -> 201 Created without owner PII
        String validSubmission = """
                {
                  "publicToken": "%s",
                  "finderName": "Jordan Reyes",
                  "finderEmail": "jordan@example.com",
                  "finderPhone": "+1 415 555 0188",
                  "foundLocation": "Equinox Civic Center Desk",
                  "message": "Found your watch on bench 3 and left it at front desk."
                }
                """.formatted(item.publicToken());

        MvcResult submitRes = mockMvc.perform(post("/api/public/recovery-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validSubmission))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.requestId").isNumber())
                .andExpect(jsonPath("$.itemName").value("Automatic Field Watch"))
                .andExpect(jsonPath("$.uniqueItemCode").value(item.uniqueItemCode()))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.submittedAt").isNotEmpty())
                .andReturn();

        assertThat(submitRes.getResponse().getContentAsString())
                .doesNotContain("alex@novaid.io")
                .doesNotContain("+1 415 555 0194")
                .doesNotContain("Alex Mercer");

        // Duplicate identical submission within cooldown -> 409 Conflict
        mockMvc.perform(post("/api/public/recovery-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validSubmission))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        // Up to 3 distinct pending messages allowed from same email, 4th blocked with 429
        for (int i = 2; i <= 3; i++) {
            mockMvc.perform(post("/api/public/recovery-requests")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "publicToken": "%s",
                                      "finderName": "Jordan Reyes",
                                      "finderEmail": "jordan@example.com",
                                      "message": "Follow-up message number %d regarding the watch pickup."
                                    }
                                    """.formatted(item.publicToken(), i)))
                    .andExpect(status().isCreated());
        }

        mockMvc.perform(post("/api/public/recovery-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "publicToken": "%s",
                                  "finderName": "Jordan Reyes",
                                  "finderEmail": "jordan@example.com",
                                  "message": "Fourth pending spam message from same finder email."
                                }
                                """.formatted(item.publicToken())))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429));

        // Different finder emails up to item window cap (10 total -> 7 more succeed, 11th -> 429)
        for (int i = 4; i <= 10; i++) {
            mockMvc.perform(post("/api/public/recovery-requests")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "publicToken": "%s",
                                      "finderName": "Finder %d",
                                      "finderEmail": "finder%d@example.com",
                                      "message": "Distinct finder report number %d for rate limit test."
                                    }
                                    """.formatted(item.publicToken(), i, i, i)))
                    .andExpect(status().isCreated());
        }

        mockMvc.perform(post("/api/public/recovery-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "publicToken": "%s",
                                  "finderName": "Finder 11",
                                  "finderEmail": "finder11@example.com",
                                  "message": "Eleventh submission exceeding per-item spam rate window."
                                }
                                """.formatted(item.publicToken())))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429));
    }

    @Test
    void ownerManagesRecoveryLifecycleAcceptRejectRecoverWithCrossUserProtection()
            throws Exception {
        CreatedItem item = createItem(userAToken, "Passport & Travel Folio", "Documents");

        // Activate Lost Mode
        mockMvc.perform(patch("/api/items/" + item.id() + "/lost-mode")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "lostModeActive": true,
                                  "lostMessage": "Lost at Montgomery BART station."
                                }
                                """))
                .andExpect(status().isOk());

        Long req1Id = submitPublicRequest(
                item.publicToken(), "David Park", "david@example.com",
                "Left at Montgomery BART station agent booth.");
        Long req2Id = submitPublicRequest(
                item.publicToken(), "Fake Finder", "spam@example.com",
                "Unclear message claiming item at unknown location.");

        // Unauthenticated requests -> 401
        mockMvc.perform(get("/api/recovery-requests")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/recovery-requests/" + req1Id)).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/recovery-requests/" + req1Id + "/accept")).andExpect(status().isUnauthorized());

        // Cross-user and Admin access blocked -> 403
        for (String unauthorizedToken : new String[] {userBToken, adminToken}) {
            mockMvc.perform(get("/api/recovery-requests/" + req1Id)
                            .header("Authorization", "Bearer " + unauthorizedToken))
                    .andExpect(status().isForbidden());

            mockMvc.perform(post("/api/recovery-requests/" + req1Id + "/accept")
                            .header("Authorization", "Bearer " + unauthorizedToken))
                    .andExpect(status().isForbidden());

            mockMvc.perform(patch("/api/recovery-requests/" + req1Id + "/status")
                            .header("Authorization", "Bearer " + unauthorizedToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"status": "RECOVERED"}
                                    """))
                    .andExpect(status().isForbidden());
        }

        // User B list is isolated
        mockMvc.perform(get("/api/recovery-requests")
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));

        // Owner lists & inspects details
        mockMvc.perform(get("/api/recovery-requests")
                        .header("Authorization", "Bearer " + userAToken)
                        .param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));

        mockMvc.perform(get("/api/recovery-requests/" + req1Id)
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.finderName").value("David Park"))
                .andExpect(jsonPath("$.finderEmail").value("david@example.com"))
                .andExpect(jsonPath("$.status").value("PENDING"));

        // Owner rejects req2
        mockMvc.perform(post("/api/recovery-requests/" + req2Id + "/reject")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ownerNotes": "Could not verify details."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectedAt").isNotEmpty())
                .andExpect(jsonPath("$.reviewedAt").isNotEmpty())
                .andExpect(jsonPath("$.ownerNotes").value("Could not verify details."));

        // Terminal REJECTED cannot transition to ACCEPTED
        mockMvc.perform(post("/api/recovery-requests/" + req2Id + "/accept")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isBadRequest());

        // Owner accepts req1
        mockMvc.perform(post("/api/recovery-requests/" + req1Id + "/accept")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ownerNotes": "Picking up at 5 PM."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.acceptedAt").isNotEmpty());

        // Owner marks req1 as RECOVERED -> transitions item to RECOVERED & clears Lost Mode
        mockMvc.perform(post("/api/recovery-requests/" + req1Id + "/recover")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"ownerNotes": "Item safely returned."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECOVERED"))
                .andExpect(jsonPath("$.itemStatus").value("RECOVERED"))
                .andExpect(jsonPath("$.recoveredAt").isNotEmpty());

        DigitalItem updatedItem = itemRepository.findById(item.id()).orElseThrow();
        assertThat(updatedItem.getStatus()).isEqualTo(ItemStatus.RECOVERED);
        assertThat(updatedItem.isLostModeActive()).isFalse();
        assertThat(updatedItem.getLostAt()).isNull();

        // Deleting an item with recovery requests cleans up cleanly without FK errors
        mockMvc.perform(delete("/api/items/" + item.id())
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk());
        assertThat(recoveryRequestRepository.findById(req1Id)).isEmpty();
    }

    @Test
    void archivedItemsRejectPublicRecoveryRequestsAndRotatedTokensAreRejected() throws Exception {
        CreatedItem item = createItem(userAToken, "Carbon Wallet", "Wallets");
        String oldToken = item.publicToken();

        // Rotate QR token -> old token rejected on recovery submission
        mockMvc.perform(post("/api/items/" + item.id() + "/qr/regenerate")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/public/recovery-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "publicToken": "%s",
                                  "finderName": "Jordan",
                                  "finderEmail": "jordan@example.com",
                                  "message": "Found wallet near station entrance."
                                }
                                """.formatted(oldToken)))
                .andExpect(status().isNotFound());

        String currentToken = itemRepository.findById(item.id()).orElseThrow().getPublicToken();

        // Archive item -> rejects public recovery submission
        mockMvc.perform(put("/api/items/" + item.id())
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Carbon Wallet",
                                  "category": "Wallets",
                                  "brand": "Ridge",
                                  "model": "Carbon",
                                  "description": "Matte black carbon wallet.",
                                  "status": "ARCHIVED"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/public/recovery-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "publicToken": "%s",
                                  "finderName": "Jordan",
                                  "finderEmail": "jordan@example.com",
                                  "message": "Found wallet near station entrance."
                                }
                                """.formatted(currentToken)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void lostModeValidatesFlagLengthWhitespaceNormalizationAndArchivedGuard() throws Exception {
        CreatedItem item = createItem(userAToken, "Sony WH-1000XM5", "Other Personal Belongings");

        // Missing required lostModeActive flag -> 400 with field validation error
        mockMvc.perform(patch("/api/items/" + item.id() + "/lost-mode")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "lostMessage": "Left on train seat."
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.lostModeActive").exists());

        // Over 500 chars after trim -> 400
        String tooLong = "x".repeat(501);
        mockMvc.perform(patch("/api/items/" + item.id() + "/lost-mode")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "lostModeActive": true,
                                  "lostMessage": "%s"
                                }
                                """.formatted(tooLong)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.lostMessage").exists());

        // Padded 500-char message trims cleanly before validation and persists trimmed
        String exact500 = "m".repeat(500);
        mockMvc.perform(patch("/api/items/" + item.id() + "/lost-mode")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "lostModeActive": true,
                                  "lostMessage": "  %s  "
                                }
                                """.formatted(exact500)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lostModeActive").value(true))
                .andExpect(jsonPath("$.lostMessage").value(exact500));

        // Blank message normalizes to null while active
        mockMvc.perform(patch("/api/items/" + item.id() + "/lost-mode")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "lostModeActive": true,
                                  "lostMessage": "   "
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lostModeActive").value(true))
                .andExpect(jsonPath("$.lostMessage").isEmpty());

        // Archived item cannot enter Lost Mode -> 400
        mockMvc.perform(put("/api/items/" + item.id())
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Sony WH-1000XM5",
                                  "category": "Other Personal Belongings",
                                  "brand": "Sony",
                                  "model": "XM5",
                                  "description": "Noise cancelling headphones in black case.",
                                  "status": "ARCHIVED"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/items/" + item.id() + "/lost-mode")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "lostModeActive": true,
                                  "lostMessage": "Trying on archived item"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Archived items cannot enter Lost Mode. Restore item status to ACTIVE first."));
    }

    private String registerAndGetToken(String fullName, String email, String password, String phone)
            throws Exception {
        RegisterRequest req = new RegisterRequest(fullName, email, password, phone, "San Francisco");
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    private CreatedItem createItem(String token, String name, String category) throws Exception {
        String payload = """
                {
                  "name": "%s",
                  "category": "%s",
                  "brand": "BrandX",
                  "model": "ModelY",
                  "description": "Detailed description for recovery testing."
                }
                """.formatted(name, category);
        MvcResult res = mockMvc.perform(post("/api/items")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return new CreatedItem(
                json.get("id").asLong(),
                json.get("uniqueItemCode").asText(),
                json.get("publicToken").asText());
    }

    private Long submitPublicRequest(
            String publicToken, String finderName, String finderEmail, String message) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/public/recovery-requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "publicToken": "%s",
                                  "finderName": "%s",
                                  "finderEmail": "%s",
                                  "message": "%s"
                                }
                                """.formatted(publicToken, finderName, finderEmail, message)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("requestId").asLong();
    }

    private record CreatedItem(Long id, String uniqueItemCode, String publicToken) {
    }
}
