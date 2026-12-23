package com.novaid.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "Full name is required.")
        @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters.")
        String fullName,

        @Size(max = 30, message = "Phone must not exceed 30 characters.")
        @Pattern(
                regexp = DtoNormalizationSupport.OPTIONAL_PHONE_REGEX,
                message = "Enter a valid phone number."
        )
        String phone,

        @Size(max = 100, message = "City must not exceed 100 characters.")
        String city,

        Boolean emailNotifications,

        Boolean recoveryAlerts,

        Boolean privacyMaskContact
) {
    public UpdateProfileRequest(String fullName, String phone, String city) {
        this(fullName, phone, city, null, null, null);
    }

    public UpdateProfileRequest {
        fullName = DtoNormalizationSupport.trim(fullName);
        phone = DtoNormalizationSupport.trimToNull(phone);
        city = DtoNormalizationSupport.trimToNull(city);
    }
}
