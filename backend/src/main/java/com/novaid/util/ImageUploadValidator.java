package com.novaid.util;

import com.novaid.exception.BadRequestException;
import java.io.IOException;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import org.springframework.web.multipart.MultipartFile;

public final class ImageUploadValidator {

    public static final long MAX_IMAGE_BYTES = 2L * 1024L * 1024L;
    private static final List<String> ALLOWED_MIME_TYPES =
            List.of("image/jpeg", "image/png", "image/webp");
    private static final List<String> ALLOWED_EXTENSIONS =
            List.of(".jpg", ".jpeg", ".png", ".webp");

    private ImageUploadValidator() {
    }

    public static String validateAndDetectExtension(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Image file must not be empty.");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new BadRequestException("Image file exceeds maximum 2 MB limit.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_MIME_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw new BadRequestException("Unsupported image type. Allowed: JPG, PNG, WEBP.");
        }

        String originalName = file.getOriginalFilename();
        if (originalName == null
                || originalName.contains("..")
                || originalName.contains("/")
                || originalName.contains("\\")
                || originalName.indexOf('\0') >= 0
                || ALLOWED_EXTENSIONS.stream()
                .noneMatch(ext -> originalName.toLowerCase(Locale.ROOT).endsWith(ext))) {
            throw new BadRequestException("Unsupported image file extension. Allowed: .jpg, .jpeg, .png, .webp.");
        }

        byte[] header;
        try {
            header = file.getInputStream().readNBytes(12);
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read uploaded image file.");
        }

        String detectedExt = detectExtensionByMagicBytes(header);
        if (detectedExt == null || !matchesDeclaredMime(contentType, detectedExt)) {
            throw new BadRequestException("File content does not match a valid JPG, PNG, or WEBP image.");
        }
        return detectedExt;
    }

    public static String sanitizeImageUrlForCreate(String imageUrl) {
        return sanitizeDataUriOrBlank(imageUrl);
    }

    public static String sanitizeImageUrlForUpdate(
            String imageUrl, Long itemId, String existingImageUrl) {
        if (imageUrl == null) {
            return null;
        }
        String trimmed = imageUrl.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        String localPrefix = "/api/items/" + itemId + "/image?file=";
        if (trimmed.startsWith(localPrefix)
                && existingImageUrl != null
                && trimmed.equals(existingImageUrl)) {
            return trimmed;
        }
        return sanitizeDataUriOrBlank(trimmed);
    }

    private static String sanitizeDataUriOrBlank(String imageUrl) {
        if (imageUrl == null) {
            return null;
        }
        String trimmed = imageUrl.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.startsWith("data:image/")) {
            validateDataUri(trimmed);
            return trimmed;
        }
        throw new BadRequestException(
                "Invalid image reference. Upload an image file or provide a valid JPG, PNG, or WEBP data URI.");
    }

    private static boolean matchesDeclaredMime(String contentType, String detectedExt) {
        String normalizedMime = contentType.toLowerCase(Locale.ROOT);
        return switch (detectedExt) {
            case ".jpg" -> "image/jpeg".equals(normalizedMime);
            case ".png" -> "image/png".equals(normalizedMime);
            case ".webp" -> "image/webp".equals(normalizedMime);
            default -> false;
        };
    }

    private static void validateDataUri(String uri) {
        int commaIndex = uri.indexOf(',');
        if (commaIndex < 0) {
            throw new BadRequestException("Malformed image data URI.");
        }
        String header = uri.substring(0, commaIndex).toLowerCase(Locale.ROOT);
        boolean allowedHeader = header.equals("data:image/jpeg;base64")
                || header.equals("data:image/jpg;base64")
                || header.equals("data:image/png;base64")
                || header.equals("data:image/webp;base64");
        if (!allowedHeader) {
            throw new BadRequestException("Unsupported image data URI format. Allowed: JPG, PNG, WEBP.");
        }

        String payload = uri.substring(commaIndex + 1);
        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(payload);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid base64 image payload.");
        }
        if (decoded.length == 0 || decoded.length > MAX_IMAGE_BYTES) {
            throw new BadRequestException("Image exceeds maximum 2 MB size limit.");
        }
        if (detectExtensionByMagicBytes(decoded) == null) {
            throw new BadRequestException("Image payload does not match JPG, PNG, or WEBP signature.");
        }
    }

    private static String detectExtensionByMagicBytes(byte[] bytes) {
        if (bytes.length >= 3
                && (bytes[0] & 0xFF) == 0xFF
                && (bytes[1] & 0xFF) == 0xD8
                && (bytes[2] & 0xFF) == 0xFF) {
            return ".jpg";
        }
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89
                && bytes[1] == 'P'
                && bytes[2] == 'N'
                && bytes[3] == 'G'
                && bytes[4] == 0x0D
                && bytes[5] == 0x0A
                && bytes[6] == 0x1A
                && bytes[7] == 0x0A) {
            return ".png";
        }
        if (bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return ".webp";
        }
        return null;
    }
}
