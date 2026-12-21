package com.novaid.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.novaid.exception.BadRequestException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

class ImageUploadValidatorTest {

    private static final byte[] PNG_BYTES = new byte[] {
            (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x00, 0x00, 0x0D
    };
    private static final byte[] JPEG_BYTES = new byte[] {
            (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0x00, 0x10, 'J', 'F', 'I', 'F'
    };
    private static final byte[] WEBP_BYTES = new byte[] {
            'R', 'I', 'F', 'F', 0x24, 0x00, 0x00, 0x00, 'W', 'E', 'B', 'P'
    };

    @Test
    void acceptsValidPngJpegAndWebpUploads() {
        MockMultipartFile png = new MockMultipartFile(
                "file", "photo.png", "image/png", PNG_BYTES);
        MockMultipartFile jpg = new MockMultipartFile(
                "file", "photo.jpeg", "image/jpeg", JPEG_BYTES);
        MockMultipartFile webp = new MockMultipartFile(
                "file", "photo.webp", "image/webp", WEBP_BYTES);

        assertThat(ImageUploadValidator.validateAndDetectExtension(png)).isEqualTo(".png");
        assertThat(ImageUploadValidator.validateAndDetectExtension(jpg)).isEqualTo(".jpg");
        assertThat(ImageUploadValidator.validateAndDetectExtension(webp)).isEqualTo(".webp");
    }

    @Test
    void rejectsExecutableScriptsSvgAndSpoofedFiles() {
        byte[] exeBytes = new byte[] {'M', 'Z', (byte) 0x90, 0x00, 0x03, 0x00, 0x00, 0x00, 0x04, 0x00, 0x00, 0x00};
        MockMultipartFile exe = new MockMultipartFile(
                "file", "payload.exe", "application/octet-stream", exeBytes);
        assertThatThrownBy(() -> ImageUploadValidator.validateAndDetectExtension(exe))
                .isInstanceOf(BadRequestException.class);

        MockMultipartFile disguisedExe = new MockMultipartFile(
                "file", "fake.jpg", "image/jpeg", exeBytes);
        assertThatThrownBy(() -> ImageUploadValidator.validateAndDetectExtension(disguisedExe))
                .isInstanceOf(BadRequestException.class);

        MockMultipartFile svg = new MockMultipartFile(
                "file", "icon.svg", "image/svg+xml", "<svg/>".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> ImageUploadValidator.validateAndDetectExtension(svg))
                .isInstanceOf(BadRequestException.class);

        MockMultipartFile mimeMismatch = new MockMultipartFile(
                "file", "photo.jpg", "image/jpeg", PNG_BYTES);
        assertThatThrownBy(() -> ImageUploadValidator.validateAndDetectExtension(mimeMismatch))
                .isInstanceOf(BadRequestException.class);

        MockMultipartFile traversalName = new MockMultipartFile(
                "file", "../../evil.png", "image/png", PNG_BYTES);
        assertThatThrownBy(() -> ImageUploadValidator.validateAndDetectExtension(traversalName))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void rejectsEmptyAndOversizedUploads() {
        MockMultipartFile empty = new MockMultipartFile(
                "file", "empty.png", "image/png", new byte[0]);
        assertThatThrownBy(() -> ImageUploadValidator.validateAndDetectExtension(empty))
                .isInstanceOf(BadRequestException.class);

        byte[] oversized = new byte[(int) ImageUploadValidator.MAX_IMAGE_BYTES + 1];
        System.arraycopy(PNG_BYTES, 0, oversized, 0, PNG_BYTES.length);
        MockMultipartFile tooBig = new MockMultipartFile(
                "file", "huge.png", "image/png", oversized);
        assertThatThrownBy(() -> ImageUploadValidator.validateAndDetectExtension(tooBig))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void sanitizesCreateAndUpdateImageUrlsSafely() {
        String validDataUri = "data:image/png;base64," + Base64.getEncoder().encodeToString(PNG_BYTES);
        assertThat(ImageUploadValidator.sanitizeImageUrlForCreate(validDataUri)).isEqualTo(validDataUri);
        assertThat(ImageUploadValidator.sanitizeImageUrlForCreate("   ")).isNull();

        assertThatThrownBy(() -> ImageUploadValidator.sanitizeImageUrlForCreate("/api/items/1/image?file=a.png"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> ImageUploadValidator.sanitizeImageUrlForCreate("https://evil.example/a.png"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> ImageUploadValidator.sanitizeImageUrlForCreate("data:image/svg+xml;base64,PHN2Zz4="))
                .isInstanceOf(BadRequestException.class);

        String existingLocal = "/api/items/7/image?file=item-7-abc.png";
        assertThat(ImageUploadValidator.sanitizeImageUrlForUpdate(existingLocal, 7L, existingLocal))
                .isEqualTo(existingLocal);
        assertThatThrownBy(() -> ImageUploadValidator.sanitizeImageUrlForUpdate(
                "/api/items/8/image?file=item-8-abc.png", 7L, existingLocal))
                .isInstanceOf(BadRequestException.class);
    }
}
