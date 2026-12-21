package com.novaid.service;

import com.novaid.dto.CreateItemRequest;
import com.novaid.dto.ItemResponse;
import com.novaid.dto.LostModeRequest;
import com.novaid.dto.PagedResponse;
import com.novaid.dto.PublicQrItemResponse;
import com.novaid.dto.QrDetailsResponse;
import com.novaid.dto.UpdateItemRequest;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface DigitalItemService {

    ItemResponse createItem(String ownerEmail, CreateItemRequest request);

    PagedResponse<ItemResponse> listMyItems(
            String ownerEmail,
            String search,
            String category,
            String status,
            int page,
            int size,
            String sortBy,
            String sortDir);

    ItemResponse getMyItemById(String ownerEmail, Long itemId);

    ItemResponse updateMyItem(String ownerEmail, Long itemId, UpdateItemRequest request);

    ItemResponse toggleLostMode(String ownerEmail, Long itemId, LostModeRequest request);

    void deleteMyItem(String ownerEmail, Long itemId);

    ItemResponse uploadItemImage(String ownerEmail, Long itemId, MultipartFile file);

    LoadedImage loadItemImage(String ownerEmail, Long itemId);

    QrDetailsResponse getQrDetails(String ownerEmail, Long itemId);

    QrImagePayload generateQrImage(String ownerEmail, Long itemId, int size);

    QrDetailsResponse regenerateQrToken(String ownerEmail, Long itemId);

    PublicQrItemResponse resolvePublicQr(String publicToken);

    record LoadedImage(Resource resource, String contentType) {
    }

    record QrImagePayload(byte[] pngBytes, String uniqueItemCode) {
    }
}
