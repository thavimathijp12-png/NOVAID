package com.novaid.controller;

import com.novaid.dto.PublicQrItemResponse;
import com.novaid.service.DigitalItemService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public/qr")
public class PublicQrController {

    private final DigitalItemService digitalItemService;

    public PublicQrController(DigitalItemService digitalItemService) {
        this.digitalItemService = digitalItemService;
    }

    @GetMapping("/{publicToken}")
    public ResponseEntity<PublicQrItemResponse> resolveQrToken(@PathVariable String publicToken) {
        return ResponseEntity.ok(digitalItemService.resolvePublicQr(publicToken));
    }
}
