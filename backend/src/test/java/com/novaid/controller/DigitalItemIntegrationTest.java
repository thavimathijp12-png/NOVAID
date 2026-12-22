package com.novaid.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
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
import com.novaid.entity.DigitalItem;
import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.repository.ActivityLogRepository;
import com.novaid.repository.DigitalItemRepository;
import com.novaid.repository.NotificationRepository;
import com.novaid.repository.RecoveryRequestRepository;
import com.novaid.repository.UserRepository;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.Comparator;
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
class DigitalItemIntegrationTest {

    private static final byte[] PNG_BYTES = new byte[] {
            (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D
    };

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private DigitalItemRepository itemRepository;

    @Autowired
    private RecoveryRequestRepository recoveryRequestRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private ActivityLogRepository activityLogRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AppProperties appProperties;

    private String userAToken;
    private Long userAId;
    private String userBToken;
    private String adminToken;

    @BeforeEach
    void setUpUsers() throws Exception {
        activityLogRepository.deleteAll();
        notificationRepository.deleteAll();
        recoveryRequestRepository.deleteAll();
        itemRepository.deleteAll();
        userRepository.deleteAll();

        AuthSession userA = registerUser("Alex Mercer", "alex@novaid.io", "User@1234");
        userAToken = userA.token();
        userAId = userA.userId();

        AuthSession userB = registerUser("Marcus Chen", "marcus@novaid.io", "User@1234");
        userBToken = userB.token();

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
    void cleanDatabaseAndUploads() throws IOException {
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
    void unauthenticatedRequestsToItemEndpointsReturn401() throws Exception {
        mockMvc.perform(get("/api/items")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/items").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/items/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/items/1").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/items/1")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/items/1/image")).andExpect(status().isUnauthorized());
    }

    @Test
    void createItemUsesAuthenticatedOwnerIgnoresForgedOwnerIdAndSupportsFullCrud() throws Exception {
        String dataUri = "data:image/png;base64," + Base64.getEncoder().encodeToString(PNG_BYTES);
        String createPayload = """
                {
                  "ownerId": 999999,
                  "uniqueItemCode": "FORGED-001",
                  "status": "LOST",
                  "name": "MacBook Pro 14 M3",
                  "category": "Laptops",
                  "brand": "Apple",
                  "model": "MacBook Pro 14 Space Black",
                  "description": "Space Black workstation in charcoal protective sleeve.",
                  "imageUrl": "%s",
                  "showPublicDescription": false,
                  "lostMessage": "If found, notify concierge."
                }
                """.formatted(dataUri);

        MvcResult createRes = mockMvc.perform(post("/api/items")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.uniqueItemCode").value(org.hamcrest.Matchers.startsWith("NVD-LP-")))
                .andExpect(jsonPath("$.name").value("MacBook Pro 14 M3"))
                .andExpect(jsonPath("$.category").value("Laptops"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.lostModeActive").value(false))
                .andExpect(jsonPath("$.showPublicDescription").value(false))
                .andExpect(jsonPath("$.ownerId").doesNotExist())
                .andReturn();

        Long itemId = objectMapper.readTree(createRes.getResponse().getContentAsString())
                .get("id").asLong();

        DigitalItem persisted = itemRepository.findById(itemId).orElseThrow();
        assertThat(persisted.getOwner().getId()).isEqualTo(userAId);
        assertThat(persisted.getUniqueItemCode()).startsWith("NVD-LP-");

        // Details
        mockMvc.perform(get("/api/items/" + itemId)
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(itemId))
                .andExpect(jsonPath("$.brand").value("Apple"));

        // Update
        String updatePayload = """
                {
                  "name": "MacBook Pro 14 M3 Max",
                  "category": "Laptops",
                  "brand": "Apple",
                  "model": "M3 Max 64GB",
                  "description": "Updated description with matte black protective shell.",
                  "status": "ARCHIVED",
                  "showPublicDescription": true,
                  "lostMessage": "Updated recovery instructions."
                }
                """;
        mockMvc.perform(put("/api/items/" + itemId)
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("MacBook Pro 14 M3 Max"))
                .andExpect(jsonPath("$.status").value("ARCHIVED"))
                .andExpect(jsonPath("$.showPublicDescription").value(true))
                .andExpect(jsonPath("$.imageUrl").value(dataUri));

        // Delete
        mockMvc.perform(delete("/api/items/" + itemId)
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        mockMvc.perform(get("/api/items/" + itemId)
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void enforcesOwnershipAgainstCrossUserAndAdminIdorAttempts() throws Exception {
        Long itemId = createItemFor(userAToken, "Carbon Wallet", "Wallets", "Ridge", "Forged Carbon",
                "Matte black carbon-fiber RFID wallet.");

        MockMultipartFile validPng = new MockMultipartFile("file", "wallet.png", "image/png", PNG_BYTES);
        mockMvc.perform(multipart("/api/items/" + itemId + "/image")
                        .file(validPng)
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk());

        String validUpdate = """
                {
                  "name": "Hijacked Name",
                  "category": "Wallets",
                  "brand": "Ridge",
                  "model": "Forged Carbon",
                  "description": "Trying to overwrite another user's item."
                }
                """;

        for (String unauthorizedToken : new String[] {userBToken, adminToken}) {
            mockMvc.perform(get("/api/items/" + itemId)
                            .header("Authorization", "Bearer " + unauthorizedToken))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403));

            mockMvc.perform(put("/api/items/" + itemId)
                            .header("Authorization", "Bearer " + unauthorizedToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(validUpdate))
                    .andExpect(status().isForbidden());

            mockMvc.perform(delete("/api/items/" + itemId)
                            .header("Authorization", "Bearer " + unauthorizedToken))
                    .andExpect(status().isForbidden());

            mockMvc.perform(multipart("/api/items/" + itemId + "/image")
                            .file(validPng)
                            .header("Authorization", "Bearer " + unauthorizedToken))
                    .andExpect(status().isForbidden());

            mockMvc.perform(get("/api/items/" + itemId + "/image")
                            .header("Authorization", "Bearer " + unauthorizedToken))
                    .andExpect(status().isForbidden());
        }

        // User B list endpoint must remain isolated
        mockMvc.perform(get("/api/items")
                        .header("Authorization", "Bearer " + userBToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void validatesInputsAndReturnsConsistentErrorResponses() throws Exception {
        String invalidPayload = """
                {
                  "name": "A",
                  "category": "Laptops",
                  "brand": "",
                  "model": "",
                  "description": "Too short"
                }
                """;

        mockMvc.perform(post("/api/items")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/items"))
                .andExpect(jsonPath("$.validationErrors.name").exists())
                .andExpect(jsonPath("$.validationErrors.brand").exists())
                .andExpect(jsonPath("$.validationErrors.model").exists())
                .andExpect(jsonPath("$.validationErrors.description").exists());

        String invalidCategoryPayload = """
                {
                  "name": "Valid Device",
                  "category": "Spaceships",
                  "brand": "Acme",
                  "model": "X1",
                  "description": "Valid description with more than ten characters."
                }
                """;
        mockMvc.perform(post("/api/items")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidCategoryPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Unsupported item category: Spaceships"));

        String externalImagePayload = """
                {
                  "name": "Valid Device",
                  "category": "Laptops",
                  "brand": "Acme",
                  "model": "X1",
                  "description": "Valid description with more than ten characters.",
                  "imageUrl": "/api/items/1/image?file=item-1-hijack.png"
                }
                """;
        mockMvc.perform(post("/api/items")
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(externalImagePayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/items/not-a-number")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void supportsSearchCategoryStatusFilteringPaginationAndSorting() throws Exception {
        Long alphaId = createItemFor(userAToken, "Alpha Laptop", "Laptops", "Apple", "M3",
                "Workstation laptop for engineering.");
        createItemFor(userAToken, "Bravo Wallet", "Wallets", "Bellroy", "Slim Sleeve",
                "Dark navy leather card wallet.");
        Long charlieId = createItemFor(userAToken, "Charlie Watch", "Watches", "Seiko", "SPB155",
                "Automatic field watch on nylon strap.");
        createItemFor(userAToken, "Delta Laptop", "Laptops", "Dell", "XPS 15",
                "Windows laptop in matte black sleeve.");
        createItemFor(userAToken, "Echo Document", "Documents", "Gov", "Passport",
                "Travel document folio with RFID pocket.");

        // User B owns an item that must never appear in User A's results
        createItemFor(userBToken, "UserB Laptop", "Laptops", "Lenovo", "ThinkPad",
                "Owned by another user and excluded from User A.");

        // Archive one item via PUT
        mockMvc.perform(put("/api/items/" + charlieId)
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Charlie Watch",
                                  "category": "Watches",
                                  "brand": "Seiko",
                                  "model": "SPB155",
                                  "description": "Automatic field watch on nylon strap.",
                                  "status": "ARCHIVED"
                                }
                                """))
                .andExpect(status().isOk());

        // Filter by category (both display name and enum name)
        mockMvc.perform(get("/api/items")
                        .header("Authorization", "Bearer " + userAToken)
                        .param("category", "Laptops"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[*].name",
                        containsInAnyOrder("Alpha Laptop", "Delta Laptop")));

        mockMvc.perform(get("/api/items")
                        .header("Authorization", "Bearer " + userAToken)
                        .param("category", "WALLETS"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Bravo Wallet"));

        // Filter by status
        mockMvc.perform(get("/api/items")
                        .header("Authorization", "Bearer " + userAToken)
                        .param("status", "ARCHIVED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(charlieId));

        // Search across name, brand, model, and uniqueItemCode
        String alphaCode = itemRepository.findById(alphaId).orElseThrow().getUniqueItemCode();
        mockMvc.perform(get("/api/items")
                        .header("Authorization", "Bearer " + userAToken)
                        .param("search", alphaCode.toLowerCase()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(alphaId));

        mockMvc.perform(get("/api/items")
                        .header("Authorization", "Bearer " + userAToken)
                        .param("search", "bellroy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Bravo Wallet"));

        // Wildcard '%' in search must be treated literally, not match all rows
        mockMvc.perform(get("/api/items")
                        .header("Authorization", "Bearer " + userAToken)
                        .param("search", "%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        // Pagination + Sorting ascending by name
        mockMvc.perform(get("/api/items")
                        .header("Authorization", "Bearer " + userAToken)
                        .param("page", "0")
                        .param("size", "2")
                        .param("sortBy", "name")
                        .param("sortDir", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false))
                .andExpect(jsonPath("$.content[0].name").value("Alpha Laptop"))
                .andExpect(jsonPath("$.content[1].name").value("Bravo Wallet"));

        mockMvc.perform(get("/api/items")
                        .header("Authorization", "Bearer " + userAToken)
                        .param("page", "2")
                        .param("size", "2")
                        .param("sortBy", "name")
                        .param("sortDir", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].name").value("Echo Document"))
                .andExpect(jsonPath("$.first").value(false))
                .andExpect(jsonPath("$.last").value(true));

        // Invalid sort field -> 400
        mockMvc.perform(get("/api/items")
                        .header("Authorization", "Bearer " + userAToken)
                        .param("sortBy", "owner.password"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void handlesSecureImageUploadRetrievalReplacementAndRejectsExecutables() throws Exception {
        Long itemId = createItemFor(userAToken, "iPhone 16 Pro", "Mobile Phones", "Apple", "A3083",
                "Titanium smartphone in matte black case.");

        // Reject executable masquerading as image
        byte[] exeBytes = "MZ\u0090\u0000executable".getBytes(StandardCharsets.ISO_8859_1);
        MockMultipartFile exeFile = new MockMultipartFile(
                "file", "malware.exe", "application/x-msdownload", exeBytes);
        mockMvc.perform(multipart("/api/items/" + itemId + "/image")
                        .file(exeFile)
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        MockMultipartFile spoofedJpg = new MockMultipartFile(
                "file", "malware.jpg", "image/jpeg", exeBytes);
        mockMvc.perform(multipart("/api/items/" + itemId + "/image")
                        .file(spoofedJpg)
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        // Reject oversized upload (> 2 MB)
        byte[] oversized = new byte[2 * 1024 * 1024 + 64];
        System.arraycopy(PNG_BYTES, 0, oversized, 0, PNG_BYTES.length);
        MockMultipartFile tooBig = new MockMultipartFile(
                "file", "large.png", "image/png", oversized);
        MvcResult oversizedResult = mockMvc.perform(multipart("/api/items/" + itemId + "/image")
                        .file(tooBig)
                        .header("Authorization", "Bearer " + userAToken))
                .andReturn();
        assertThat(oversizedResult.getResponse().getStatus()).isIn(400, 413);

        // Upload valid PNG
        MockMultipartFile validPng = new MockMultipartFile(
                "file", "iphone.png", "image/png", PNG_BYTES);
        MvcResult uploadResult = mockMvc.perform(multipart("/api/items/" + itemId + "/image")
                        .file(validPng)
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl").value(
                        org.hamcrest.Matchers.startsWith("/api/items/" + itemId + "/image?file=item-" + itemId + "-")))
                .andReturn();

        String imageUrl = objectMapper.readTree(uploadResult.getResponse().getContentAsString())
                .get("imageUrl").asText();

        // Retrieve uploaded image
        mockMvc.perform(get("/api/items/" + itemId + "/image")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(content().bytes(PNG_BYTES));

        // Edit metadata while keeping existing local imageUrl
        mockMvc.perform(put("/api/items/" + itemId)
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "iPhone 16 Pro Max",
                                  "category": "Mobile Phones",
                                  "brand": "Apple",
                                  "model": "A3083",
                                  "description": "Titanium smartphone in matte black case.",
                                  "imageUrl": "%s"
                                }
                                """.formatted(imageUrl)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl").value(imageUrl));

        // Clear image via empty string and verify image endpoint returns 404
        mockMvc.perform(put("/api/items/" + itemId)
                        .header("Authorization", "Bearer " + userAToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "iPhone 16 Pro Max",
                                  "category": "Mobile Phones",
                                  "brand": "Apple",
                                  "model": "A3083",
                                  "description": "Titanium smartphone in matte black case.",
                                  "imageUrl": ""
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imageUrl").isEmpty());

        mockMvc.perform(get("/api/items/" + itemId + "/image")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void replacesStoredItemImageCleanlyAndRemovesReplacedFilePostCommit() throws Exception {
        Long itemId = createItemFor(userAToken, "Pixel 9 Pro", "Mobile Phones", "Google", "GEC77",
                "Porcelain smartphone inside matte bumper case.");

        MvcResult firstUpload = mockMvc.perform(multipart("/api/items/" + itemId + "/image")
                        .file(new MockMultipartFile("file", "first.png", "image/png", PNG_BYTES))
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andReturn();
        String firstUrl = objectMapper.readTree(firstUpload.getResponse().getContentAsString())
                .get("imageUrl").asText();
        String firstFileName = firstUrl.substring(("/api/items/" + itemId + "/image?file=").length());

        byte[] replacementPng = new byte[] {
                (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x01, 0x02, 0x03, 0x04
        };
        MvcResult secondUpload = mockMvc.perform(multipart("/api/items/" + itemId + "/image")
                        .file(new MockMultipartFile("file", "second.png", "image/png", replacementPng))
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andReturn();
        String secondUrl = objectMapper.readTree(secondUpload.getResponse().getContentAsString())
                .get("imageUrl").asText();
        String secondFileName = secondUrl.substring(("/api/items/" + itemId + "/image?file=").length());

        assertThat(secondFileName).isNotEqualTo(firstFileName);
        Path uploadRoot = Path.of(appProperties.getStorage().getUploadDir()).toAbsolutePath().normalize();
        assertThat(Files.exists(uploadRoot.resolve(firstFileName))).isFalse();
        assertThat(Files.exists(uploadRoot.resolve(secondFileName))).isTrue();

        mockMvc.perform(get("/api/items/" + itemId + "/image")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(content().bytes(replacementPng));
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

    private Long createItemFor(
            String token, String name, String category, String brand, String model, String description)
            throws Exception {
        String payload = """
                {
                  "name": "%s",
                  "category": "%s",
                  "brand": "%s",
                  "model": "%s",
                  "description": "%s"
                }
                """.formatted(name, category, brand, model, description);

        MvcResult res = mockMvc.perform(post("/api/items")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private record AuthSession(String token, Long userId) {
    }
}
