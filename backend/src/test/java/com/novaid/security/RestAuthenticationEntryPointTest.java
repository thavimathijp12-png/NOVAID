package com.novaid.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.novaid.dto.ApiErrorResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.InsufficientAuthenticationException;

class RestAuthenticationEntryPointTest {

    private ObjectMapper objectMapper;
    private RestAuthenticationEntryPoint entryPoint;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        entryPoint = new RestAuthenticationEntryPoint(objectMapper);
    }

    @Test
    void commenceUsesDefaultMessageWhenNoCustomAuthErrorIsPresent() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/items");
        MockHttpServletResponse response = new MockHttpServletResponse();

        entryPoint.commence(request, response, new InsufficientAuthenticationException("Missing"));

        assertThat(response.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
        assertThat(response.getContentType()).isEqualTo(MediaType.APPLICATION_JSON_VALUE);
        ApiErrorResponse error = objectMapper.readValue(response.getContentAsByteArray(), ApiErrorResponse.class);
        assertThat(error.status()).isEqualTo(401);
        assertThat(error.message()).isEqualTo("Authentication is required to access this resource.");
        assertThat(error.path()).isEqualTo("/api/items");
    }

    @Test
    void commenceUsesJwtFilterAttributeWhenPresent() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/dashboard/summary");
        request.setAttribute(JwtAuthenticationFilter.AUTH_ERROR_ATTR, "JWT token has expired.");
        MockHttpServletResponse response = new MockHttpServletResponse();

        entryPoint.commence(request, response, new InsufficientAuthenticationException("Expired"));

        assertThat(response.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
        ApiErrorResponse error = objectMapper.readValue(response.getContentAsByteArray(), ApiErrorResponse.class);
        assertThat(error.message()).isEqualTo("JWT token has expired.");
        assertThat(error.path()).isEqualTo("/api/dashboard/summary");
    }
}
