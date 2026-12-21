package com.novaid.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.LuminanceSource;
import com.google.zxing.Result;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.novaid.config.AppProperties;
import com.novaid.exception.BadRequestException;
import com.novaid.service.impl.ZxingQrCodeServiceImpl;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Base64;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ZxingQrCodeServiceImplTest {

    private ZxingQrCodeServiceImpl qrCodeService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getFrontend().setBaseUrl("http://localhost:5173/");
        qrCodeService = new ZxingQrCodeServiceImpl(props);
    }

    @Test
    void buildsNormalizedRecoveryUrlAndScannableQrCodePng() throws Exception {
        String recoveryUrl = qrCodeService.buildRecoveryUrl("nvq_8f4a9c2e71b04d3a92e1abcd");
        assertThat(recoveryUrl).isEqualTo("http://localhost:5173/recover/nvq_8f4a9c2e71b04d3a92e1abcd");

        byte[] pngBytes = qrCodeService.generateQrPng(recoveryUrl, 300);
        assertThat(pngBytes).hasSizeGreaterThan(100);
        assertThat(pngBytes[0]).isEqualTo((byte) 0x89);
        assertThat(pngBytes[1]).isEqualTo((byte) 'P');
        assertThat(pngBytes[2]).isEqualTo((byte) 'N');
        assertThat(pngBytes[3]).isEqualTo((byte) 'G');

        String decoded = decodeQrPng(pngBytes);
        assertThat(decoded).isEqualTo(recoveryUrl);

        String dataUri = qrCodeService.generateQrDataUri(recoveryUrl, 256);
        assertThat(dataUri).startsWith("data:image/png;base64,");
        byte[] decodedBase64 = Base64.getDecoder().decode(dataUri.substring("data:image/png;base64,".length()));
        assertThat(decodeQrPng(decodedBase64)).isEqualTo(recoveryUrl);
    }

    @Test
    void rejectsInvalidSizeAndBlankContent() {
        assertThatThrownBy(() -> qrCodeService.generateQrPng("  ", 300))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> qrCodeService.generateQrPng("https://novaid.io/recover/nvq_1234", 64))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> qrCodeService.generateQrPng("https://novaid.io/recover/nvq_1234", 2048))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> qrCodeService.buildRecoveryUrl(" "))
                .isInstanceOf(BadRequestException.class);
    }

    private String decodeQrPng(byte[] pngBytes) throws Exception {
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(pngBytes));
        assertThat(image).isNotNull();
        LuminanceSource source = new BufferedImageLuminanceSource(image);
        BinaryBitmap bitmap = new BinaryBitmap(new HybridBinarizer(source));
        Result result = new QRCodeReader().decode(bitmap);
        return result.getText();
    }
}
