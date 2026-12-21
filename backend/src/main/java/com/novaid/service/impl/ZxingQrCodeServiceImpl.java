package com.novaid.service.impl;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.novaid.config.AppProperties;
import com.novaid.exception.BadRequestException;
import com.novaid.service.QrCodeService;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class ZxingQrCodeServiceImpl implements QrCodeService {

    private static final int MIN_QR_SIZE = 128;
    private static final int MAX_QR_SIZE = 1024;

    private final String frontendBaseUrl;

    public ZxingQrCodeServiceImpl(AppProperties appProperties) {
        String configured = appProperties.getFrontend().getBaseUrl();
        if (configured == null || configured.isBlank()) {
            this.frontendBaseUrl = "http://localhost:5173";
        } else {
            this.frontendBaseUrl = configured.trim().replaceAll("/+$", "");
        }
    }

    @Override
    public byte[] generateQrPng(String content, int size) {
        if (content == null || content.isBlank()) {
            throw new BadRequestException("QR content must not be blank.");
        }
        if (size < MIN_QR_SIZE || size > MAX_QR_SIZE) {
            throw new BadRequestException(
                    "QR image size must be between " + MIN_QR_SIZE + " and " + MAX_QR_SIZE + " pixels.");
        }

        Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.CHARACTER_SET, StandardCharsets.UTF_8.name());
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN, 2);

        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, size, size, hints);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", out);
            return out.toByteArray();
        } catch (WriterException | IOException ex) {
            throw new IllegalStateException("Failed to generate QR code image.", ex);
        }
    }

    @Override
    public String generateQrDataUri(String content, int size) {
        byte[] png = generateQrPng(content, size);
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(png);
    }

    @Override
    public String buildRecoveryUrl(String publicToken) {
        if (publicToken == null || publicToken.isBlank()) {
            throw new BadRequestException("Public QR token is required.");
        }
        return frontendBaseUrl + "/recover/" + publicToken.trim();
    }
}
