package com.novaid.controller;

import com.novaid.dto.ApiResponse;
import com.novaid.dto.CreateItemRequest;
import com.novaid.dto.ItemResponse;
import com.novaid.dto.LostModeRequest;
import com.novaid.dto.PagedResponse;
import com.novaid.dto.QrDetailsResponse;
import com.novaid.dto.UpdateItemRequest;
import com.novaid.security.UserPrincipal;
import com.novaid.service.DigitalItemService;
import com.novaid.service.DigitalItemService.LoadedImage;
import com.novaid.service.DigitalItemService.QrImagePayload;
import com.novaid.service.QrCodeService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/items")
public class DigitalItemController {

    private final DigitalItemService digitalItemService;

    public DigitalItemController(DigitalItemService digitalItemService) {
        this.digitalItemService = digitalItemService;
    }

    @PostMapping
    public ResponseEntity<ItemResponse> createItem(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateItemRequest request) {
        ItemResponse created = digitalItemService.createItem(principal.getUsername(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<PagedResponse<ItemResponse>> listItems(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(defaultValue = "updatedAt") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        PagedResponse<ItemResponse> response = digitalItemService.listMyItems(
                principal.getUsername(),
                search,
                category,
                status,
                page,
                size,
                sortBy,
                sortDir);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ItemResponse> getItemById(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ResponseEntity.ok(digitalItemService.getMyItemById(principal.getUsername(), id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ItemResponse> updateItem(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateItemRequest request) {
        return ResponseEntity.ok(digitalItemService.updateMyItem(principal.getUsername(), id, request));
    }

    @PatchMapping("/{id}/lost-mode")
    public ResponseEntity<ItemResponse> toggleLostMode(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody LostModeRequest request) {
        return ResponseEntity.ok(digitalItemService.toggleLostMode(principal.getUsername(), id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteItem(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        digitalItemService.deleteMyItem(principal.getUsername(), id);
        return ResponseEntity.ok(ApiResponse.ok("Digital item deleted successfully.", null));
    }

    @PostMapping(value = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ItemResponse> uploadItemImage(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(digitalItemService.uploadItemImage(principal.getUsername(), id, file));
    }

    @GetMapping("/{id}/image")
    public ResponseEntity<Resource> getItemImage(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        LoadedImage loaded = digitalItemService.loadItemImage(principal.getUsername(), id);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(loaded.contentType()));
        headers.setContentDisposition(ContentDisposition.inline().build());
        headers.setCacheControl(CacheControl.noStore().mustRevalidate());
        return ResponseEntity.ok()
                .headers(headers)
                .body(loaded.resource());
    }

    @GetMapping("/{id}/qr")
    public ResponseEntity<QrDetailsResponse> getQrDetails(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ResponseEntity.ok(digitalItemService.getQrDetails(principal.getUsername(), id));
    }

    @GetMapping("/{id}/qr/image")
    public ResponseEntity<byte[]> getQrImage(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @RequestParam(defaultValue = "" + QrCodeService.DEFAULT_QR_SIZE) int size,
            @RequestParam(defaultValue = "false") boolean download) {
        QrImagePayload payload = digitalItemService.generateQrImage(principal.getUsername(), id, size);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.IMAGE_PNG);
        headers.setCacheControl(CacheControl.noStore().mustRevalidate());
        String filename = payload.uniqueItemCode() + "-qr.png";
        ContentDisposition disposition = download
                ? ContentDisposition.attachment().filename(filename).build()
                : ContentDisposition.inline().filename(filename).build();
        headers.setContentDisposition(disposition);
        return ResponseEntity.ok()
                .headers(headers)
                .body(payload.pngBytes());
    }

    @PostMapping("/{id}/qr/regenerate")
    public ResponseEntity<QrDetailsResponse> regenerateQrToken(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id) {
        return ResponseEntity.ok(digitalItemService.regenerateQrToken(principal.getUsername(), id));
    }
}
