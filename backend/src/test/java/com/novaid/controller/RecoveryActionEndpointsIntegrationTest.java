package com.novaid.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.novaid.dto.RecoveryActionRequest;
import com.novaid.entity.DigitalItem;
import com.novaid.entity.ItemCategory;
import com.novaid.entity.ItemStatus;
import com.novaid.entity.RecoveryRequest;
import com.novaid.entity.RecoveryStatus;
import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.repository.DigitalItemRepository;
import com.novaid.repository.RecoveryRequestRepository;
import com.novaid.repository.UserRepository;
import com.novaid.security.JwtService;
import java.time.Instant;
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
class RecoveryActionEndpointsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DigitalItemRepository itemRepository;

    @Autowired
    private RecoveryRequestRepository recoveryRequestRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Test
    void acceptAndRecoverActionEndpointsEnforceOwnershipAndClearLostMode() throws Exception {
        User owner = persistUser("action.owner@novaid.io");
        User outsider = persistUser("action.outsider@novaid.io");

        DigitalItem item = new DigitalItem();
        item.setOwner(owner);
        item.setUniqueItemCode("NVD-WL-880011");
        item.setPublicToken("nvq_action_tok_880011");
        item.setName("Titanium Wallet");
        item.setCategory(ItemCategory.WALLETS);
        item.setBrand("Ridge");
        item.setModel("Titanium");
        item.setDescription("Wallet with engraving inside card tray.");
        item.setStatus(ItemStatus.LOST);
        item.setLostModeActive(true);
        item.setLostAt(Instant.now().minusSeconds(1200));
        item = itemRepository.save(item);

        RecoveryRequest pending = new RecoveryRequest();
        pending.setItem(item);
        pending.setOwner(owner);
        pending.setSubmittedPublicToken(item.getPublicToken());
        pending.setFinderName("Jordan Finder");
        pending.setFinderEmail("jordan.finder@example.org");
        pending.setMessage("Found near train station platform 3.");
        pending.setSubmissionFingerprint("fp_action_test_1");
        pending.setStatus(RecoveryStatus.PENDING);
        pending = recoveryRequestRepository.save(pending);

        String ownerJwt = jwtService.generateToken(owner);
        String outsiderJwt = jwtService.generateToken(outsider);

        // Outsider cannot trigger accept/reject/recover
        mockMvc.perform(post("/api/recovery-requests/" + pending.getId() + "/accept")
                        .header("Authorization", "Bearer " + outsiderJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RecoveryActionRequest("Unauthorized"))))
                .andExpect(status().isForbidden());

        // Owner accepts recovery request
        mockMvc.perform(post("/api/recovery-requests/" + pending.getId() + "/accept")
                        .header("Authorization", "Bearer " + ownerJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RecoveryActionRequest("Meeting at lobby"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.ownerNotes").value("Meeting at lobby"));

        // Owner completes recovery -> clears Lost Mode and transitions item to RECOVERED
        mockMvc.perform(post("/api/recovery-requests/" + pending.getId() + "/recover")
                        .header("Authorization", "Bearer " + ownerJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RecoveryActionRequest("Returned safely"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECOVERED"));

        DigitalItem updatedItem = itemRepository.findById(item.getId()).orElseThrow();
        assertThat(updatedItem.getStatus()).isEqualTo(ItemStatus.RECOVERED);
        assertThat(updatedItem.isLostModeActive()).isFalse();
        assertThat(updatedItem.getLostAt()).isNull();
    }

    private User persistUser(String email) {
        User user = new User();
        user.setFullName("Action Tester");
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode("StrongPass!123"));
        user.setRole(Role.USER);
        user.setActive(true);
        return userRepository.save(user);
    }
}
