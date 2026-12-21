package com.novaid.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequest(
        @NotBlank(message = "Full name is required.")
        @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters.")
        String fullName,

        @Size(max = 30, message = "Phone must not exceed 30 characters.")
        String phone,

        @Size(max = 100, message = "City must not exceed 100 characters.")
        String city
) {
}
