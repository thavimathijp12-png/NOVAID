package com.novaid.service;

public interface QrCodeService {

    int DEFAULT_QR_SIZE = 300;

    byte[] generateQrPng(String content, int size);

    String generateQrDataUri(String content, int size);

    String buildRecoveryUrl(String publicToken);
}
