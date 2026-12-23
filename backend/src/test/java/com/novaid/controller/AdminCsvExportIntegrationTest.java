package com.novaid.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.repository.UserRepository;
import com.novaid.security.JwtService;
import com.novaid.service.ActivityLogService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AdminCsvExportIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private ActivityLogService activityLogService;

    @Test
    void adminCanExportActivityLogsCsvWhileStandardUserReceivesForbidden() throws Exception {
        User admin = createUser("csv.admin@novaid.io", Role.ADMIN);
        User member = createUser("csv.user@novaid.io", Role.USER);
        activityLogService.record(admin.getEmail(), admin.getId(), "AUDIT_CHECK", "SYSTEM", "=HYPERLINK(\"bad\")");

        String adminJwt = jwtService.generateToken(admin);
        String userJwt = jwtService.generateToken(member);

        mockMvc.perform(get("/api/admin/activity-logs/export")
                        .header("Authorization", "Bearer " + userJwt))
                .andExpect(status().isForbidden());

        MvcResult result = mockMvc.perform(get("/api/admin/activity-logs/export")
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", containsString("text/csv")))
                .andExpect(header().string("Content-Disposition",
                        "attachment; filename=\"novaid-activity-logs.csv\""))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body).startsWith("\"id\",\"timestamp\",\"action\",\"actorEmail\",\"actorUserId\",\"target\",\"detail\"");
        assertThat(body).contains("AUDIT_CHECK");
        assertThat(body).contains("\"'=HYPERLINK(\"\"bad\"\")\"");
    }

    private User createUser(String email, Role role) {
        User user = new User();
        user.setFullName("CSV Test Account");
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode("StrongPass!123"));
        user.setRole(role);
        user.setActive(true);
        return userRepository.save(user);
    }
}
