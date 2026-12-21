package com.novaid.util;

import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Cryptographically strong token generator for public QR identifiers and asset codes.
 */
public final class TokenGenerator {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final HexFormat HEX_FORMAT = HexFormat.of();

    private TokenGenerator() {
    }

    public static String generatePublicToken() {
        byte[] bytes = new byte[12];
        SECURE_RANDOM.nextBytes(bytes);
        return "nvq_" + HEX_FORMAT.formatHex(bytes);
    }

    public static String generateUniqueItemCode(String categoryPrefix) {
        String prefix = (categoryPrefix == null || categoryPrefix.isBlank()) ? "OB" : categoryPrefix;
        int numericPart = 100000 + SECURE_RANDOM.nextInt(900000);
        return "NVD-" + prefix + "-" + numericPart;
    }
}
