package com.novaid.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record SubmitRecoveryRequest(
        @NotBlank(message = "Public QR token is required.")
        @Pattern(
                regexp = DtoNormalizationSupport.PUBLIC_TOKEN_REGEX,
                message = "Invalid QR token format."
        )
        String publicToken,

        @NotBlank(message = "Finder name is required.")
        @Size(min = 2, max = 100, message = "Finder name must be between 2 and 100 characters.")
        String finderName,

        @NotBlank(message = "Finder contact email is required.")
        @Email(message = "Please provide a valid finder contact email address.")
        @Size(max = 180, message = "Finder email must not exceed 180 characters.")
        String finderEmail,

        @Size(max = 60, message = "Finder phone must not exceed 60 characters.")
        String finderPhone,

        @Size(max = 200, message = "Found location must not exceed 200 characters.")
        String foundLocation,

        @NotBlank(message = "Recovery message is required.")
        @Size(min = 10, max = 2000, message = "Recovery message must be between 10 and 2000 characters.")
        String message
) {
    public SubmitRecoveryRequest {
        publicToken = DtoNormalizationSupport.trim(publicToken);
        finderName = DtoNormalizationSupport.trim(finderName);
        finderEmail = DtoNormalizationSupport.normalizeEmail(finderEmail);
        finderPhone = DtoNormalizationSupport.trimToNull(finderPhone);
        foundLocation = DtoNormalizationSupport.trimToNull(foundLocation);
        message = DtoNormalizationSupport.trim(message);
    }
}
