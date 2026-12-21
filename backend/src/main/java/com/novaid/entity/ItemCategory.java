package com.novaid.entity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.novaid.exception.BadRequestException;
import java.util.Arrays;

public enum ItemCategory {
    MOBILE_PHONES("Mobile Phones", "MP"),
    LAPTOPS("Laptops", "LP"),
    WALLETS("Wallets", "WL"),
    BAGS("Bags", "BG"),
    WATCHES("Watches", "WT"),
    DOCUMENTS("Documents", "DC"),
    CERTIFICATES("Certificates", "CT"),
    OTHER_PERSONAL_BELONGINGS("Other Personal Belongings", "OB");

    private final String displayName;
    private final String codePrefix;

    ItemCategory(String displayName, String codePrefix) {
        this.displayName = displayName;
        this.codePrefix = codePrefix;
    }

    @JsonValue
    public String getDisplayName() {
        return displayName;
    }

    public String getCodePrefix() {
        return codePrefix;
    }

    @JsonCreator
    public static ItemCategory fromValue(String value) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("Item category is required.");
        }
        String trimmed = value.trim();
        return Arrays.stream(values())
                .filter(c -> c.displayName.equalsIgnoreCase(trimmed)
                        || c.name().equalsIgnoreCase(trimmed))
                .findFirst()
                .orElseThrow(() -> new BadRequestException(
                        "Unsupported item category: " + trimmed));
    }
}
