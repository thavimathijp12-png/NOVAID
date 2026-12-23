package com.novaid.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.novaid.config.AppProperties;
import com.novaid.config.CorsConfig;
import com.novaid.config.SecurityConfig;
import com.novaid.dto.HealthResponse;
import com.novaid.security.CustomUserDetailsService;
import com.novaid.security.JwtAuthenticationFilter;
import com.novaid.security.JwtProperties;
import com.novaid.security.JwtService;
import com.novaid.security.RestAccessDeniedHandler;
import com.novaid.security.RestAuthenticationEntryPoint;
import com.novaid.service.HealthService;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(HealthController.class)
@ActiveProfiles("test")
@Import({
        SecurityConfig.class,
        CorsConfig.class,
        AppProperties.class,
        JwtProperties.class,
        JwtService.class,
        JwtAuthenticationFilter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class
})
class HealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private HealthService healthService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void returnsUpHealthPayload() throws Exception {
        when(healthService.checkHealth()).thenReturn(
                new HealthResponse("UP", "novaid-backend", "0.1.0", "test", "UP", Instant.now(), 4L));

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("UP"))
                .andExpect(jsonPath("$.data.database").value("UP"))
                .andExpect(jsonPath("$.data.databaseLatencyMs").value(4));
    }

    @Test
    void returnsDegradedStatusWhenDatabaseDown() throws Exception {
        when(healthService.checkHealth()).thenReturn(
                new HealthResponse("DEGRADED", "novaid-backend", "0.1.0", "test", "DOWN", Instant.now()));

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("DEGRADED"))
                .andExpect(jsonPath("$.data.database").value("DOWN"));
    }
}
