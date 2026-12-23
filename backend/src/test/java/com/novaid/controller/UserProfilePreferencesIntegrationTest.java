package com.novaid.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.novaid.dto.RegisterRequest;
import com.novaid.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserProfilePreferencesIntegrationTest {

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
    void persistsPrivacyAndNotificationPreferencesAcrossProfileReads() throws Exception {
        RegisterRequest reg = new RegisterRequest(
                "Alex Mercer", "alex@novaid.io", "User@1234", "+1 415 555 0194", "San Francisco");
        MvcResult regRes = mockMvc.perform(postRequest("/api/auth/register", objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.emailNotifications").value(true))
                .andExpect(jsonPath("$.user.recoveryAlerts").value(true))
                .andExpect(jsonPath("$.user.privacyMaskContact").value(true))
                .andReturn();
        String token = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("token").asText();

        String prefsPayload = """
                {
                  "fullName": "Alex Mercer",
                  "phone": "+1 415 555 0194",
                  "city": "San Francisco",
                  "emailNotifications": false,
                  "recoveryAlerts": true,
                  "privacyMaskContact": false
                }
                """;
        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(prefsPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emailNotifications").value(false))
                .andExpect(jsonPath("$.recoveryAlerts").value(true))
                .andExpect(jsonPath("$.privacyMaskContact").value(false));

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.emailNotifications").value(false))
                .andExpect(jsonPath("$.recoveryAlerts").value(true))
                .andExpect(jsonPath("$.privacyMaskContact").value(false));

        var saved = userRepository.findByEmailIgnoreCase("alex@novaid.io").orElseThrow();
        assertThat(saved.isEmailNotifications()).isFalse();
        assertThat(saved.isRecoveryAlerts()).isTrue();
        assertThat(saved.isPrivacyMaskContact()).isFalse();
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder postRequest(
            String url, String body) {
        return org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(url)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body);
    }
}
