package com.novaid.dto;

import com.novaid.entity.ItemCategory;
import com.novaid.entity.ItemStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UpdateItemRequest(
        @NotBlank(message = "Item name is required.")
        @Size(min = 2, max = 120, message = "Item name must be between 2 and 120 characters.")
        String name,

        @NotNull(message = "Item category is required.")
        ItemCategory category,

        @NotBlank(message = "Brand is required.")
        @Size(max = 80, message = "Brand must not exceed 80 characters.")
        String brand,

        @NotBlank(message = "Model is required.")
        @Size(max = 100, message = "Model must not exceed 100 characters.")
        String model,

        @NotBlank(message = "Description is required.")
        @Size(min = 10, max = 2000, message = "Description must be between 10 and 2000 characters.")
        String description,

        String imageUrl,

        ItemStatus status,

        Boolean showPublicDescription,

        @Size(max = 500, message = "Lost message must not exceed 500 characters.")
        String lostMessage
) {
    public UpdateItemRequest {
        name = DtoNormalizationSupport.trim(name);
        brand = DtoNormalizationSupport.trim(brand);
        model = DtoNormalizationSupport.trim(model);
        description = DtoNormalizationSupport.trim(description);
        imageUrl = DtoNormalizationSupport.trim(imageUrl);
        lostMessage = DtoNormalizationSupport.trimToNull(lostMessage);
    }
}
