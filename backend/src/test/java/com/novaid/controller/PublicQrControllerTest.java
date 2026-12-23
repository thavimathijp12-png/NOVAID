package com.novaid.controller;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.novaid.config.AppProperties;
import com.novaid.config.CorsConfig;
import com.novaid.config.SecurityConfig;
import com.novaid.dto.PublicQrItemResponse;
import com.novaid.entity.ItemStatus;
import com.novaid.exception.ResourceNotFoundException;
import com.novaid.security.CustomUserDetailsService;
import com.novaid.security.JwtAuthenticationFilter;
import com.novaid.security.JwtProperties;
import com.novaid.security.JwtService;
import com.novaid.security.RestAccessDeniedHandler;
import com.novaid.security.RestAuthenticationEntryPoint;
import com.novaid.service.DigitalItemService;
import java.time.Instant;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PublicQrController.class)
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
class PublicQrControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DigitalItemService digitalItemService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    void resolveQrTokenSetsNoStoreCacheHeaderAndReturnsPrivacySafePayload() throws Exception {
        PublicQrItemResponse payload = new PublicQrItemResponse(
                "nvq_public_1234",
                "NVD-LP-100001",
                "MacBook Pro 14",
                "Laptops",
                "Apple",
                "M3",
                "Space Black laptop",
                null,
                ItemStatus.LOST,
                true,
                Instant.parse("2026-12-20T10:00:00Z"),
                "Please hand to airport reception.",
                "Verified NOVAID Owner");
        when(digitalItemService.resolvePublicQr("nvq_public_1234")).thenReturn(payload);

        mockMvc.perform(get("/api/public/qr/nvq_public_1234"))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", Matchers.containsString("no-store")))
                .andExpect(jsonPath("$.uniqueItemCode").value("NVD-LP-100001"))
                .andExpect(jsonPath("$.lostModeActive").value(true))
                .andExpect(jsonPath("$.ownerAlias").value("Verified NOVAID Owner"));
    }

    @Test
    void resolveQrTokenReturns404WhenTokenNotFound() throws Exception {
        when(digitalItemService.resolvePublicQr("nvq_missing"))
                .thenThrow(new ResourceNotFoundException("QR token not found."));

        mockMvc.perform(get("/api/public/qr/nvq_missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("QR token not found."));
    }
}
