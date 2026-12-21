package com.novaid.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.LuminanceSource;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.novaid.dto.LoginRequest;
import com.novaid.dto.RegisterRequest;
import com.novaid.entity.DigitalItem;
import com.novaid.entity.ItemCategory;
import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.repository.ActivityLogRepository;
import com.novaid.repository.DigitalItemRepository;
import com.novaid.repository.NotificationRepository;
import com.novaid.repository.RecoveryRequestRepository;
import com.novaid.repository.UserRepository;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Base64;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class QrIdentityIntegrationTest {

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

        AuthSession userA = registerUser("Alex Mercer", "alex@novaid.io", "User@1234", "+1 415 555 0194", "San Francisco");
        userAToken = userA.token();
        userAId = userA.userId();

        AuthSession userB = registerUser("Marcus Chen", "marcus@novaid.io", "User@1234", "+1 206 555 0148", "Seattle");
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
    void cleanDatabase() {
        activityLogRepository.deleteAll();
        notificationRepository.deleteAll();
        recoveryRequestRepository.deleteAll();
        itemRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void generatesUniquePublicTokensAndEnforcesDatabaseUniquenessConstraint() throws Exception {
        Set<String> tokens = new HashSet<>();
        Long firstItemId = null;
        for (int i = 0; i < 5; i++) {
            CreatedItem created = createItem(
                    userAToken,
                    "Protected Asset " + i,
                    "Laptops",
                    "Apple",
                    "MacBook Pro",
                    "Asset description number " + i + " for uniqueness verification.",
                    true);
            if (firstItemId == null) {
                firstItemId = created.id();
            }
            assertThat(created.publicToken()).startsWith("nvq_");
            assertThat(created.publicToken()).hasSize(28);
            tokens.add(created.publicToken());
        }
        assertThat(tokens).hasSize(5);

        String existingToken = itemRepository.findById(firstItemId).orElseThrow().getPublicToken();
        User owner = userRepository.findById(userAId).orElseThrow();

        DigitalItem duplicateTokenItem = new DigitalItem();
        duplicateTokenItem.setOwner(owner);
        duplicateTokenItem.setUniqueItemCode("NVD-LP-999991");
        duplicateTokenItem.setPublicToken(existingToken);
        duplicateTokenItem.setName("Duplicate Token Item");
        duplicateTokenItem.setCategory(ItemCategory.LAPTOPS);
        duplicateTokenItem.setBrand("Dell");
        duplicateTokenItem.setModel("XPS");
        duplicateTokenItem.setDescription("Testing DB unique constraint on public_token.");

        assertThatThrownBy(() -> itemRepository.saveAndFlush(duplicateTokenItem))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void ownerCanGetQrDetailsAndDownloadValidScannableQrCodeImage() throws Exception {
        CreatedItem created = createItem(
                userAToken,
                "MacBook Pro 14 M3",
                "Laptops",
                "Apple",
                "Space Black",
                "Engraved workstation inside dark charcoal sleeve.",
                true);

        MvcResult qrDetailsRes = mockMvc.perform(get("/api/items/" + created.id() + "/qr")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemId").value(created.id()))
                .andExpect(jsonPath("$.itemName").value("MacBook Pro 14 M3"))
                .andExpect(jsonPath("$.uniqueItemCode").value(created.uniqueItemCode()))
                .andExpect(jsonPath("$.publicToken").value(created.publicToken()))
                .andExpect(jsonPath("$.recoveryUrl").value("http://localhost:5173/recover/" + created.publicToken()))
                .andExpect(jsonPath("$.qrImageUrl").value(org.hamcrest.Matchers.startsWith("data:image/png;base64,")))
                .andReturn();

        String qrImageDataUri = objectMapper.readTree(qrDetailsRes.getResponse().getContentAsString())
                .get("qrImageUrl").asText();
        byte[] dataUriBytes = Base64.getDecoder()
                .decode(qrImageDataUri.substring("data:image/png;base64,".length()));
        assertThat(decodeQrPng(dataUriBytes))
                .isEqualTo("http://localhost:5173/recover/" + created.publicToken());

        MvcResult imageRes = mockMvc.perform(get("/api/items/" + created.id() + "/qr/image")
                        .param("size", "320")
                        .param("download", "true")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"" + created.uniqueItemCode() + "-qr.png\""))
                .andReturn();

        byte[] pngBytes = imageRes.getResponse().getContentAsByteArray();
        assertThat(decodeQrPng(pngBytes))
                .isEqualTo("http://localhost:5173/recover/" + created.publicToken());

        mockMvc.perform(get("/api/items/" + created.id() + "/qr/image")
                        .param("size", "50")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void publicEndpointResolvesItemWithPrivacySafeProjectionAndRejectsInvalidTokens() throws Exception {
        CreatedItem visibleDescItem = createItem(
                userAToken,
                "Passport & Travel Folio",
                "Documents",
                "Bellroy",
                "Travel Folio",
                "Dark navy leather document folio.",
                true);

        MvcResult publicRes = mockMvc.perform(get("/api/public/qr/" + visibleDescItem.publicToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicToken").value(visibleDescItem.publicToken()))
                .andExpect(jsonPath("$.uniqueItemCode").value(visibleDescItem.uniqueItemCode()))
                .andExpect(jsonPath("$.itemName").value("Passport & Travel Folio"))
                .andExpect(jsonPath("$.category").value("Documents"))
                .andExpect(jsonPath("$.brand").value("Bellroy"))
                .andExpect(jsonPath("$.model").value("Travel Folio"))
                .andExpect(jsonPath("$.description").value("Dark navy leather document folio."))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.lostModeActive").value(false))
                .andExpect(jsonPath("$.ownerAlias").value("Verified NOVAID Owner"))
                .andExpect(jsonPath("$.id").doesNotExist())
                .andExpect(jsonPath("$.ownerId").doesNotExist())
                .andExpect(jsonPath("$.ownerEmail").doesNotExist())
                .andExpect(jsonPath("$.phone").doesNotExist())
                .andReturn();

        String rawJson = publicRes.getResponse().getContentAsString();
        assertThat(rawJson).doesNotContain("alex@novaid.io");
        assertThat(rawJson).doesNotContain("Alex Mercer");
        assertThat(rawJson).doesNotContain("+1 415 555 0194");
        assertThat(rawJson).doesNotContain("San Francisco");

        // Hidden description check
        CreatedItem hiddenDescItem = createItem(
                userAToken,
                "Private Ledger",
                "Other Personal Belongings",
                "Moleskine",
                "Hardcover",
                "Private description that must not appear publicly.",
                false);

        mockMvc.perform(get("/api/public/qr/" + hiddenDescItem.publicToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Protected item description hidden by owner."));

        // Unknown / revoked token -> 404
        mockMvc.perform(get("/api/public/qr/nvq_000000000000000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // Malformed token -> 400
        mockMvc.perform(get("/api/public/qr/bad"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void regenerateQrTokenRotatesTokenAndInvalidatesPreviousTokenImmediately() throws Exception {
        CreatedItem created = createItem(
                userAToken,
                "Automatic Field Watch",
                "Watches",
                "Seiko",
                "SPB155",
                "Stainless steel watch on charcoal nylon strap.",
                true);
        String oldToken = created.publicToken();

        // Old token works initially
        mockMvc.perform(get("/api/public/qr/" + oldToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemName").value("Automatic Field Watch"));

        // Regenerate
        MvcResult regenRes = mockMvc.perform(post("/api/items/" + created.id() + "/qr/regenerate")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itemId").value(created.id()))
                .andExpect(jsonPath("$.publicToken").value(org.hamcrest.Matchers.startsWith("nvq_")))
                .andExpect(jsonPath("$.qrImageUrl").value(org.hamcrest.Matchers.startsWith("data:image/png;base64,")))
                .andReturn();

        String newToken = objectMapper.readTree(regenRes.getResponse().getContentAsString())
                .get("publicToken").asText();
        assertThat(newToken).isNotEqualTo(oldToken);

        // Old token must now be invalid (404)
        mockMvc.perform(get("/api/public/qr/" + oldToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // New token must resolve publicly
        mockMvc.perform(get("/api/public/qr/" + newToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.publicToken").value(newToken))
                .andExpect(jsonPath("$.itemName").value("Automatic Field Watch"));

        // Newly generated QR image must encode the new recovery URL
        byte[] pngBytes = mockMvc.perform(get("/api/items/" + created.id() + "/qr/image")
                        .header("Authorization", "Bearer " + userAToken))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsByteArray();
        assertThat(decodeQrPng(pngBytes)).isEqualTo("http://localhost:5173/recover/" + newToken);
    }

    @Test
    void enforcesAuthenticationAndOwnerAuthorizationOnAllQrEndpoints() throws Exception {
        CreatedItem created = createItem(
                userAToken,
                "iPhone 16 Pro",
                "Mobile Phones",
                "Apple",
                "A3083",
                "Titanium smartphone in matte black case.",
                true);

        // Unauthenticated requests -> 401
        mockMvc.perform(get("/api/items/" + created.id() + "/qr"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/items/" + created.id() + "/qr/image"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/items/" + created.id() + "/qr/regenerate"))
                .andExpect(status().isUnauthorized());

        // Cross-user and Admin attempts -> 403
        for (String unauthorizedToken : new String[] {userBToken, adminToken}) {
            mockMvc.perform(get("/api/items/" + created.id() + "/qr")
                            .header("Authorization", "Bearer " + unauthorizedToken))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403));

            mockMvc.perform(get("/api/items/" + created.id() + "/qr/image")
                            .header("Authorization", "Bearer " + unauthorizedToken))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403));

            mockMvc.perform(post("/api/items/" + created.id() + "/qr/regenerate")
                            .header("Authorization", "Bearer " + unauthorizedToken))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403));
        }

        // Token must remain unchanged after unauthorized attempts
        assertThat(itemRepository.findById(created.id()).orElseThrow().getPublicToken())
                .isEqualTo(created.publicToken());
    }

    private AuthSession registerUser(
            String fullName, String email, String password, String phone, String city) throws Exception {
        RegisterRequest req = new RegisterRequest(fullName, email, password, phone, city);
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode json = objectMapper.readTree(res.getResponse().getContentAsString());
        return new AuthSession(json.get("token").asText(), json.get("user").get("id").asLong());
    }

    private CreatedItem createItem(
            String token,
            String name,
            String category,
            String brand,
            String model,
            String description,
            boolean showPublicDescription) throws Exception {
        String payload = """
                {
                  "name": "%s",
                  "category": "%s",
                  "brand": "%s",
                  "model": "%s",
                  "description": "%s",
                  "showPublicDescription": %s
                }
                """.formatted(name, category, brand, model, description, showPublicDescription);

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

    private String decodeQrPng(byte[] pngBytes) throws Exception {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(pngBytes));
        assertThat(image).isNotNull();
        LuminanceSource source = new BufferedImageLuminanceSource(image);
        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));
        return new QRCodeReader().decode(bitmap).getText();
    }

    private record AuthSession(String token, Long userId) {
    }

    private record CreatedItem(Long id, String uniqueItemCode, String publicToken) {
    }
}
