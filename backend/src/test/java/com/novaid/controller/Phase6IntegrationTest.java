package com.novaid.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.novaid.dto.LoginRequest;
import com.novaid.dto.RegisterRequest;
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
class Phase6IntegrationTest {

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

    private String userAToken;
    private Long userAId;
    private String userBToken;
    private Long userBId;
    private String adminToken;
    private Long adminId;

    @BeforeEach
    void setUpUsers() throws Exception {
        cleanDatabase();

        AuthSession userA = registerUser("Alex Mercer", "alex@novaid.io", "User@1234");
        userAToken = userA.token();
        userAId = userA.userId();

        AuthSession userB = registerUser("Marcus Chen", "marcus@novaid.io", "User@1234");
        userBToken = userB.token();
        userBId = userB.userId();

        User admin = new User();
        admin.setFullName("Elena Vance");
        admin.setEmail("admin@novaid.io");
        admin.setPassword(passwordEncoder.encode("Admin@1234"));
        admin.setRole(Role.ADMIN);
        admin.setActive(true);
        admin = userRepository.save(admin);
        adminId = admin.getId();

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
    void notificationsTriggerAutomaticallyAndEnforceOwnershipPaginationAndReadTracking() throws Exception {
        CreatedItem laptop = createItem(userAToken, "MacBook Pro 14", "Laptops");
        CreatedItem userBWallet = createItem(userBToken, "UserB Wallet", "Wallets");

        // Unauthenticated -> 401
        mockMvc.perform(get("/api/notifications")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/notifications/unread-count")).andExpect(status().isUnauthorized());

        // Public finder submits recovery request for User A's laptop -> triggers RECOVERY_REQUEST notification
        Long req1Id = submitPublicRequest(
                laptop.publicToken(), "Jordan Reyes", "jordan@example.com",
                "Found laptop at Terminal 2 Gate B14.");
        Long req2Id = submitPublicRequest(
                laptop.publicToken(), "Sam Lee", "sam@example.com",
                "Also saw a laptop near lounge desk.");

        // Owner accepts req1 and rejects req2 -> triggers RECOVERY_STATUS notifications
        mockMvc.perform(post("/api/recovery-requests/" + req1Id + "/accept")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/recovery-requests/" + req2Id + "/reject")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk());

        // Owner marks req1 as recovered -> triggers RECOVERY_COMPLETED notification
        mockMvc.perform(post("/api/recovery-requests/" + req1Id + "/recover")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk());

        // User B gets a notification on their own item to verify cross-user isolation
        submitPublicRequest(
                userBWallet.publicToken(), "Chris Park", "chris@example.com",
                "Found wallet near coffee shop.");

        // User A should have 5 unread notifications (2 submissions + accept + reject + recover)
        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(5));

        MvcResult listPage0 = mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + userAToken)
                        .param("page", "0")
                        .param("size", "3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content", hasSize(3)))
                .andExpect(jsonPath("$.content[*].type", hasItem("RECOVERY_COMPLETED")))
                .andReturn();

        Long firstNotifId = objectMapper.readTree(listPage0.getResponse().getContentAsString())
                .get("content").get(0).get("id").asLong();

        // Cross-user and Admin cannot mark User A's notification as read -> 403
        mockMvc.perform(patch("/api/notifications/" + firstNotifId + "/read")
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/notifications/" + firstNotifId + "/read")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());

        // Owner marks one notification as read
        mockMvc.perform(patch("/api/notifications/" + firstNotifId + "/read")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.read").value(true))
                .andExpect(jsonPath("$.readAt").isNotEmpty());

        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(4));

        mockMvc.perform(get("/api/notifications")
                        .header("Authorization", "Bearer " + userAToken)
                        .param("unreadOnly", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(4));

        // Mark all as read for User A -> User B's unread count must remain untouched (1)
        mockMvc.perform(patch("/api/notifications/read-all")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.updatedCount").value(4));

        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(0));

        mockMvc.perform(get("/api/notifications/unread-count")
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unreadCount").value(1));
    }

    @Test
    void dashboardSummaryAggregatesOwnerMetricsWithStrictUserIsolation() throws Exception {
        mockMvc.perform(get("/api/dashboard/summary")).andExpect(status().isUnauthorized());

        CreatedItem activeItem = createItem(userAToken, "iPhone 16 Pro", "Mobile Phones");
        CreatedItem lostItem = createItem(userAToken, "Field Watch", "Watches");
        CreatedItem recoveredItem = createItem(userAToken, "Travel Folio", "Documents");

        // User B registers an item & receives a request (must NOT affect User A's dashboard)
        CreatedItem userBItem = createItem(userBToken, "UserB Bag", "Bags");
        submitPublicRequest(userBItem.publicToken(), "Finder B", "finderb@example.com",
                "Found User B bag at train station.");

        // Put lostItem in Lost Mode
        mockMvc.perform(patch("/api/items/" + lostItem.id() + "/lost-mode")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"lostModeActive": true, "lostMessage": "Lost at gym."}
                                """))
                .andExpect(status().isOk());

        // Pending request on lostItem
        submitPublicRequest(lostItem.publicToken(), "Finder One", "finder1@example.com",
                "Found watch at front desk.");

        // Request marked RECOVERED on recoveredItem
        Long recReqId = submitPublicRequest(recoveredItem.publicToken(), "Finder Two", "finder2@example.com",
                "Found document folio at concourse.");
        mockMvc.perform(post("/api/recovery-requests/" + recReqId + "/recover")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk());

        // User A dashboard summary
        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(3))
                .andExpect(jsonPath("$.activeItems").value(1))
                .andExpect(jsonPath("$.lostItems").value(1))
                .andExpect(jsonPath("$.recoveredItems").value(1))
                .andExpect(jsonPath("$.pendingRecoveryRequests").value(1))
                .andExpect(jsonPath("$.unreadNotifications").value(4))
                .andExpect(jsonPath("$.recentItems", hasSize(3)))
                .andExpect(jsonPath("$.recentActivity", hasSize(4)))
                .andExpect(jsonPath("$.recoveryBreakdown.pending").value(1))
                .andExpect(jsonPath("$.recoveryBreakdown.recovered").value(1))
                .andExpect(jsonPath("$.recoveryBreakdown.accepted").value(0));

        // User B dashboard summary remains completely isolated
        mockMvc.perform(get("/api/dashboard/summary")
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.activeItems").value(1))
                .andExpect(jsonPath("$.lostItems").value(0))
                .andExpect(jsonPath("$.pendingRecoveryRequests").value(1))
                .andExpect(jsonPath("$.unreadNotifications").value(1));
    }

    @Test
    void adminEndpointsEnforceAdminRoleProvideOverviewManagementAndAuditLogs() throws Exception {
        CreatedItem laptop = createItem(userAToken, "MacBook Pro 14", "Laptops");
        mockMvc.perform(patch("/api/items/" + laptop.id() + "/lost-mode")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"lostModeActive": true, "lostMessage": "Lost at airport."}
                                """))
                .andExpect(status().isOk());
        submitPublicRequest(laptop.publicToken(), "Jordan Reyes", "jordan@example.com",
                "Found laptop at airport lounge.");

        // Non-admin USER must receive 403 on ALL admin endpoints
        String[] adminGetPaths = {
                "/api/admin/overview",
                "/api/admin/users",
                "/api/admin/items",
                "/api/admin/recovery-requests",
                "/api/admin/activity-logs"
        };
        for (String path : adminGetPaths) {
            mockMvc.perform(get(path))
                    .andExpect(status().isUnauthorized());
            mockMvc.perform(get(path).header("Authorization", "Bearer " + userAToken))
                    .andExpect(status().isForbidden());
        }
        mockMvc.perform(patch("/api/admin/users/" + userBId + "/toggle-status")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isForbidden());

        // Admin overview
        mockMvc.perform(get("/api/admin/overview")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").value(3))
                .andExpect(jsonPath("$.activeUsers").value(3))
                .andExpect(jsonPath("$.suspendedUsers").value(0))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.activeItems").value(0))
                .andExpect(jsonPath("$.lostItems").value(1))
                .andExpect(jsonPath("$.recoveredItems").value(0))
                .andExpect(jsonPath("$.archivedItems").value(0))
                .andExpect(jsonPath("$.totalRecoveryRequests").value(1))
                .andExpect(jsonPath("$.pendingRecoveries").value(1))
                .andExpect(jsonPath("$.acceptedRecoveries").value(0))
                .andExpect(jsonPath("$.inProgressRecoveries").value(0))
                .andExpect(jsonPath("$.recoveredRequests").value(0))
                .andExpect(jsonPath("$.rejectedRecoveries").value(0))
                .andExpect(jsonPath("$.recentLogs").isNotEmpty());

        // Admin users list (never exposes passwords)
        MvcResult usersRes = mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("search", "alex"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].email").value("alex@novaid.io"))
                .andExpect(jsonPath("$.content[0].itemCount").value(1))
                .andExpect(jsonPath("$.content[0].password").doesNotExist())
                .andReturn();
        assertThat(usersRes.getResponse().getContentAsString()).doesNotContain("$2");

        // Admin cannot suspend another ADMIN account
        mockMvc.perform(patch("/api/admin/users/" + adminId + "/toggle-status")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isBadRequest());

        // Admin suspends User B -> User B login blocked, overview suspendedUsers = 1
        mockMvc.perform(patch("/api/admin/users/" + userBId + "/toggle-status")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUSPENDED"))
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("marcus@novaid.io", "User@1234"))))
                .andExpect(status().isForbidden());

        // Admin items & recovery requests
        mockMvc.perform(get("/api/admin/items")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("status", "LOST"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].ownerEmail").value("alex@novaid.io"));

        mockMvc.perform(get("/api/admin/recovery-requests")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].finderEmail").value("jordan@example.com"));

        // Admin activity logs contain audited actions and never leak passwords
        MvcResult logsRes = mockMvc.perform(get("/api/admin/activity-logs")
                        .header("Authorization", "Bearer " + adminToken)
                        .param("size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].action", hasItem("USER_REGISTERED")))
                .andExpect(jsonPath("$.content[*].action", hasItem("ITEM_REGISTERED")))
                .andExpect(jsonPath("$.content[*].action", hasItem("LOST_MODE_ENABLED")))
                .andExpect(jsonPath("$.content[*].action", hasItem("RECOVERY_REQUEST_SUBMITTED")))
                .andExpect(jsonPath("$.content[*].action", hasItem("USER_STATUS_UPDATED")))
                .andReturn();
        assertThat(logsRes.getResponse().getContentAsString())
                .doesNotContain("User@1234")
                .doesNotContain("Admin@1234");
    }

    private AuthSession registerUser(String fullName, String email, String password) throws Exception {
        RegisterRequest req = new RegisterRequest(fullName, email, password, null, null);
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return new AuthSession(json.get("token").asText(), json.get("user").get("id").asLong());
    }

    private CreatedItem createItem(String token, String name, String category) throws Exception {
        String payload = """
                {
                  "name": "%s",
                  "category": "%s",
                  "brand": "BrandX",
                  "model": "ModelY",
                  "description": "Protected belonging for Phase 6 integration tests."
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

    private record AuthSession(String token, Long userId) {
    }

    private record CreatedItem(Long id, String uniqueItemCode, String publicToken) {
    }
}
