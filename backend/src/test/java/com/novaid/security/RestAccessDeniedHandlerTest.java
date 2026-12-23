package com.novaid.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.novaid.dto.ApiErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;

class RestAccessDeniedHandlerTest {

    @Test
    void handleWritesStructuredForbiddenResponseWithoutExposingExceptionDetail() throws Exception {
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        RestAccessDeniedHandler handler = new RestAccessDeniedHandler(objectMapper);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/admin/overview");
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.handle(request, response, new AccessDeniedException("internal role stack info"));

        assertThat(response.getStatus()).isEqualTo(HttpStatus.FORBIDDEN.value());
        assertThat(response.getContentType()).isEqualTo(MediaType.APPLICATION_JSON_VALUE);
        ApiErrorResponse error = objectMapper.readValue(response.getContentAsByteArray(), ApiErrorResponse.class);
        assertThat(error.status()).isEqualTo(403);
        assertThat(error.message()).isEqualTo("You do not have permission to access this resource.");
        assertThat(error.path()).isEqualTo("/api/admin/overview");
    }
}
