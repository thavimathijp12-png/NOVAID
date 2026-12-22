package com.novaid.service.impl;

import com.novaid.config.AppProperties;
import com.novaid.dto.CreateItemRequest;
import com.novaid.dto.ItemResponse;
import com.novaid.dto.LostModeRequest;
import com.novaid.dto.PagedResponse;
import com.novaid.dto.PublicQrItemResponse;
import com.novaid.dto.QrDetailsResponse;
import com.novaid.dto.UpdateItemRequest;
import com.novaid.entity.DigitalItem;
import com.novaid.entity.ItemCategory;
import com.novaid.entity.ItemStatus;
import com.novaid.entity.NotificationType;
import com.novaid.entity.User;
import com.novaid.exception.BadRequestException;
import com.novaid.exception.ResourceNotFoundException;
import com.novaid.exception.UnauthorizedOperationException;
import com.novaid.repository.DigitalItemRepository;
import com.novaid.repository.DigitalItemSpecifications;
import com.novaid.repository.RecoveryRequestRepository;
import com.novaid.repository.UserRepository;
import com.novaid.service.ActivityLogService;
import com.novaid.service.DigitalItemService;
import com.novaid.service.NotificationService;
import com.novaid.service.QrCodeService;
import com.novaid.util.ImageUploadValidator;
import com.novaid.util.TokenGenerator;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.PathResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DigitalItemServiceImpl implements DigitalItemService {

    private static final Logger log = LoggerFactory.getLogger(DigitalItemServiceImpl.class);
    private static final Set<String> ALLOWED_SORT_FIELDS =
            Set.of("createdAt", "updatedAt", "name", "category", "brand", "model", "status", "uniqueItemCode", "id");

    private static final Pattern PUBLIC_TOKEN_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]{4,64}$");

    private final DigitalItemRepository itemRepository;
    private final RecoveryRequestRepository recoveryRequestRepository;
    private final UserRepository userRepository;
    private final QrCodeService qrCodeService;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;
    private final Path uploadRoot;

    public DigitalItemServiceImpl(
            DigitalItemRepository itemRepository,
            RecoveryRequestRepository recoveryRequestRepository,
            UserRepository userRepository,
            QrCodeService qrCodeService,
            NotificationService notificationService,
            ActivityLogService activityLogService,
            AppProperties appProperties) {
        this.itemRepository = itemRepository;
        this.recoveryRequestRepository = recoveryRequestRepository;
        this.userRepository = userRepository;
        this.qrCodeService = qrCodeService;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
        this.uploadRoot = Path.of(appProperties.getStorage().getUploadDir())
                .toAbsolutePath()
                .normalize();
    }

    @Override
    @Transactional
    public ItemResponse createItem(String ownerEmail, CreateItemRequest request) {
        User owner = findUserByEmail(ownerEmail);

        DigitalItem item = new DigitalItem();
        item.setOwner(owner);
        item.setUniqueItemCode(nextUniqueItemCode(request.category()));
        item.setPublicToken(nextUniquePublicToken());
        item.setName(request.name().trim());
        item.setCategory(request.category());
        item.setBrand(request.brand().trim());
        item.setModel(request.model().trim());
        item.setDescription(request.description().trim());
        item.setImageUrl(ImageUploadValidator.sanitizeImageUrlForCreate(request.imageUrl()));
        item.setStatus(ItemStatus.ACTIVE);
        item.setLostModeActive(false);
        item.setShowPublicDescription(request.showPublicDescription() == null
                || request.showPublicDescription());
        item.setLostMessage(trimToNull(request.lostMessage()));

        DigitalItem saved = itemRepository.save(item);
        activityLogService.record(
                owner.getEmail(),
                owner.getId(),
                "ITEM_REGISTERED",
                saved.getUniqueItemCode(),
                "Registered new item \"" + saved.getName() + "\".");
        log.info("Registered digital item id={} code={} ownerId={}",
                saved.getId(), saved.getUniqueItemCode(), owner.getId());
        return ItemResponse.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<ItemResponse> listMyItems(
            String ownerEmail,
            String search,
            String category,
            String status,
            int page,
            int size,
            String sortBy,
            String sortDir) {
        User owner = findUserByEmail(ownerEmail);
        Pageable pageable = buildPageable(page, size, sortBy, sortDir);

        ItemCategory parsedCategory = parseOptionalCategory(category);
        ItemStatus parsedStatus = parseOptionalStatus(status);

        Specification<DigitalItem> spec = DigitalItemSpecifications.ownedByWithFilters(
                owner.getId(), search, parsedCategory, parsedStatus);

        Page<ItemResponse> mapped = itemRepository.findAll(spec, pageable).map(ItemResponse::from);
        return PagedResponse.from(mapped);
    }

    @Override
    @Transactional(readOnly = true)
    public ItemResponse getMyItemById(String ownerEmail, Long itemId) {
        DigitalItem item = findOwnedItem(ownerEmail, itemId);
        return ItemResponse.from(item);
    }

    @Override
    @Transactional
    public ItemResponse updateMyItem(String ownerEmail, Long itemId, UpdateItemRequest request) {
        DigitalItem item = findOwnedItem(ownerEmail, itemId);

        item.setName(request.name().trim());
        item.setCategory(request.category());
        item.setBrand(request.brand().trim());
        item.setModel(request.model().trim());
        item.setDescription(request.description().trim());
        String replacedImageToDelete = null;
        if (request.imageUrl() != null) {
            String previousImageUrl = item.getImageUrl();
            String sanitized = ImageUploadValidator.sanitizeImageUrlForUpdate(
                    request.imageUrl(), item.getId(), previousImageUrl);
            if (!Objects.equals(previousImageUrl, sanitized)) {
                replacedImageToDelete = previousImageUrl;
            }
            item.setImageUrl(sanitized);
        }
        if (request.status() != null) {
            item.setStatus(request.status());
            boolean isLost = request.status() == ItemStatus.LOST;
            item.setLostModeActive(isLost);
            if (isLost && item.getLostAt() == null) {
                item.setLostAt(Instant.now());
            } else if (!isLost) {
                item.setLostAt(null);
            }
        }
        if (request.showPublicDescription() != null) {
            item.setShowPublicDescription(request.showPublicDescription());
        }
        if (request.lostMessage() != null) {
            item.setLostMessage(trimToNull(request.lostMessage()));
        }

        DigitalItem saved = itemRepository.save(item);
        deleteStoredImageAfterCommit(replacedImageToDelete, saved.getId());
        activityLogService.record(
                saved.getOwner().getEmail(),
                saved.getOwner().getId(),
                "ITEM_UPDATED",
                saved.getUniqueItemCode(),
                "Updated metadata for item \"" + saved.getName() + "\".");
        return ItemResponse.from(saved);
    }

    @Override
    @Transactional
    public ItemResponse toggleLostMode(String ownerEmail, Long itemId, LostModeRequest request) {
        DigitalItem item = findOwnedItem(ownerEmail, itemId);
        boolean activating = Boolean.TRUE.equals(request.lostModeActive());

        if (activating) {
            if (item.getStatus() == ItemStatus.ARCHIVED) {
                throw new BadRequestException(
                        "Archived items cannot enter Lost Mode. Restore item status to ACTIVE first.");
            }
            item.setLostModeActive(true);
            item.setStatus(ItemStatus.LOST);
            Instant effectiveLostAt = request.lostAt() != null
                    ? request.lostAt()
                    : (item.getLostAt() != null ? item.getLostAt() : Instant.now());
            item.setLostAt(effectiveLostAt);
        } else {
            item.setLostModeActive(false);
            item.setLostAt(null);
            if (item.getStatus() == ItemStatus.LOST) {
                item.setStatus(ItemStatus.ACTIVE);
            }
        }

        if (request.lostMessage() != null) {
            item.setLostMessage(trimToNull(request.lostMessage()));
        }

        DigitalItem saved = itemRepository.save(item);
        notificationService.createNotification(
                saved.getOwner(),
                NotificationType.LOST_MODE,
                activating ? "Lost Mode Activated" : "Lost Mode Deactivated",
                (activating ? "Lost Mode was enabled" : "Lost Mode was disabled")
                        + " for \"" + saved.getName() + "\" (" + saved.getUniqueItemCode() + ").",
                saved.getId(),
                null);
        activityLogService.record(
                saved.getOwner().getEmail(),
                saved.getOwner().getId(),
                activating ? "LOST_MODE_ENABLED" : "LOST_MODE_DISABLED",
                saved.getUniqueItemCode(),
                (activating ? "Enabled" : "Disabled") + " Lost Mode for \"" + saved.getName() + "\".");
        log.info("Updated Lost Mode itemId={} active={} ownerId={}",
                saved.getId(), saved.isLostModeActive(), saved.getOwner().getId());
        return ItemResponse.from(saved);
    }

    @Override
    @Transactional
    public void deleteMyItem(String ownerEmail, Long itemId) {
        DigitalItem item = findOwnedItem(ownerEmail, itemId);
        String imageToDelete = item.getImageUrl();
        recoveryRequestRepository.deleteByItemId(item.getId());
        itemRepository.delete(item);
        deleteStoredImageAfterCommit(imageToDelete, item.getId());
        activityLogService.record(
                item.getOwner().getEmail(),
                item.getOwner().getId(),
                "ITEM_DELETED",
                item.getUniqueItemCode(),
                "Deleted item \"" + item.getName() + "\".");
        log.info("Deleted digital item id={} ownerId={}", itemId, item.getOwner().getId());
    }

    @Override
    @Transactional
    public ItemResponse uploadItemImage(String ownerEmail, Long itemId, MultipartFile file) {
        DigitalItem item = findOwnedItem(ownerEmail, itemId);
        String ext = ImageUploadValidator.validateAndDetectExtension(file);

        String fileName = "item-" + item.getId() + "-" + UUID.randomUUID() + ext;
        Path target = resolveSafeImagePath(fileName);

        try (InputStream inputStream = file.getInputStream()) {
            Files.createDirectories(uploadRoot);
            Files.copy(inputStream, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store item image.", ex);
        }

        scheduleFileCleanupOnRollback(target, item.getId());
        String previousImageUrl = item.getImageUrl();
        item.setImageUrl("/api/items/" + item.getId() + "/image?file=" + fileName);

        DigitalItem saved;
        try {
            saved = itemRepository.save(item);
        } catch (RuntimeException ex) {
            if (!TransactionSynchronizationManager.isSynchronizationActive()) {
                deleteFileQuietly(target, item.getId(), "orphaned image upload");
            }
            throw ex;
        }

        deleteStoredImageAfterCommit(previousImageUrl, saved.getId());
        return ItemResponse.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public LoadedImage loadItemImage(String ownerEmail, Long itemId) {
        DigitalItem item = findOwnedItem(ownerEmail, itemId);
        String url = item.getImageUrl();
        String marker = "/api/items/" + item.getId() + "/image?file=";
        if (url == null || !url.startsWith(marker)) {
            throw new ResourceNotFoundException("No uploaded image found for this item.");
        }

        String fileName = url.substring(marker.length());
        Path filePath = resolveSafeImagePath(fileName);
        if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            throw new ResourceNotFoundException("Stored item image file was not found.");
        }

        String contentType = switch (fileName.substring(fileName.lastIndexOf('.')).toLowerCase(Locale.ROOT)) {
            case ".png" -> "image/png";
            case ".webp" -> "image/webp";
            default -> "image/jpeg";
        };
        return new LoadedImage(new PathResource(filePath), contentType);
    }

    @Override
    @Transactional(readOnly = true)
    public QrDetailsResponse getQrDetails(String ownerEmail, Long itemId) {
        DigitalItem item = findOwnedItem(ownerEmail, itemId);
        return buildQrDetailsResponse(item);
    }

    @Override
    @Transactional(readOnly = true)
    public QrImagePayload generateQrImage(String ownerEmail, Long itemId, int size) {
        DigitalItem item = findOwnedItem(ownerEmail, itemId);
        String recoveryUrl = qrCodeService.buildRecoveryUrl(item.getPublicToken());
        byte[] pngBytes = qrCodeService.generateQrPng(recoveryUrl, size);
        return new QrImagePayload(pngBytes, item.getUniqueItemCode());
    }

    @Override
    @Transactional
    public QrDetailsResponse regenerateQrToken(String ownerEmail, Long itemId) {
        DigitalItem item = findOwnedItem(ownerEmail, itemId);
        String previousToken = item.getPublicToken();
        String nextToken = nextUniquePublicToken();
        while (nextToken.equals(previousToken)) {
            nextToken = nextUniquePublicToken();
        }
        item.setPublicToken(nextToken);
        DigitalItem saved = itemRepository.save(item);
        activityLogService.record(
                saved.getOwner().getEmail(),
                saved.getOwner().getId(),
                "QR_TOKEN_REGENERATED",
                saved.getUniqueItemCode(),
                "Rotated public QR token for \"" + saved.getName() + "\".");
        log.info("Regenerated public QR token for itemId={} ownerId={}",
                saved.getId(), saved.getOwner().getId());
        return buildQrDetailsResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PublicQrItemResponse resolvePublicQr(String publicToken) {
        if (publicToken == null || !PUBLIC_TOKEN_PATTERN.matcher(publicToken.trim()).matches()) {
            throw new BadRequestException("Invalid QR token format.");
        }
        String normalized = publicToken.trim();
        DigitalItem item = itemRepository.findByPublicToken(normalized)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "This NOVAID QR identifier is invalid or has been revoked by its owner."));
        return PublicQrItemResponse.from(item);
    }

    private QrDetailsResponse buildQrDetailsResponse(DigitalItem item) {
        String recoveryUrl = qrCodeService.buildRecoveryUrl(item.getPublicToken());
        String qrDataUri = qrCodeService.generateQrDataUri(recoveryUrl, QrCodeService.DEFAULT_QR_SIZE);
        return QrDetailsResponse.from(item, recoveryUrl, qrDataUri);
    }

    private DigitalItem findOwnedItem(String ownerEmail, Long itemId) {
        User caller = findUserByEmail(ownerEmail);
        DigitalItem item = itemRepository.findById(itemId)
                .orElseThrow(() -> new ResourceNotFoundException("Digital item not found."));
        if (!item.getOwner().getId().equals(caller.getId())) {
            throw new UnauthorizedOperationException("Access denied: you do not own this item.");
        }
        return item;
    }

    private User findUserByEmail(String email) {
        String normalized = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        return userRepository.findByEmailIgnoreCase(normalized)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found."));
    }

    private String nextUniqueItemCode(ItemCategory category) {
        for (int attempt = 0; attempt < 10; attempt++) {
            String candidate = TokenGenerator.generateUniqueItemCode(category.getCodePrefix());
            if (!itemRepository.existsByUniqueItemCode(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to generate unique item identifier.");
    }

    private String nextUniquePublicToken() {
        for (int attempt = 0; attempt < 10; attempt++) {
            String candidate = TokenGenerator.generatePublicToken();
            if (!itemRepository.existsByPublicToken(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to generate unique public QR token.");
    }

    private Pageable buildPageable(int page, int size, String sortBy, String sortDir) {
        if (page < 0) {
            throw new BadRequestException("Page index must not be negative.");
        }
        if (size < 1 || size > 100) {
            throw new BadRequestException("Page size must be between 1 and 100.");
        }
        String field = (sortBy == null || sortBy.isBlank()) ? "updatedAt" : sortBy.trim();
        if (!ALLOWED_SORT_FIELDS.contains(field)) {
            throw new BadRequestException("Unsupported sort field: " + field);
        }
        Sort.Direction direction;
        if (sortDir == null || sortDir.isBlank() || "desc".equalsIgnoreCase(sortDir.trim())) {
            direction = Sort.Direction.DESC;
        } else if ("asc".equalsIgnoreCase(sortDir.trim())) {
            direction = Sort.Direction.ASC;
        } else {
            throw new BadRequestException("Unsupported sort direction: " + sortDir);
        }
        return PageRequest.of(page, size, Sort.by(direction, field));
    }

    private ItemCategory parseOptionalCategory(String category) {
        if (category == null || category.isBlank() || "ALL".equalsIgnoreCase(category.trim())) {
            return null;
        }
        return ItemCategory.fromValue(category);
    }

    private ItemStatus parseOptionalStatus(String status) {
        if (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status.trim())) {
            return null;
        }
        return ItemStatus.fromValue(status);
    }

    private Path resolveSafeImagePath(String fileName) {
        if (fileName == null || fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
            throw new BadRequestException("Invalid image filename.");
        }
        Path resolved = uploadRoot.resolve(fileName).normalize();
        if (!resolved.startsWith(uploadRoot)) {
            throw new BadRequestException("Invalid image storage path.");
        }
        return resolved;
    }

    private Path resolveLocalImagePath(String imageUrl, Long itemId) {
        String marker = "/api/items/" + itemId + "/image?file=";
        if (imageUrl == null || !imageUrl.startsWith(marker)) {
            return null;
        }
        String fileName = imageUrl.substring(marker.length());
        try {
            return resolveSafeImagePath(fileName);
        } catch (BadRequestException ex) {
            log.warn("Invalid stored image reference for itemId={}: {}", itemId, ex.getMessage());
            return null;
        }
    }

    private void deleteStoredImageAfterCommit(String imageUrl, Long itemId) {
        Path oldPath = resolveLocalImagePath(imageUrl, itemId);
        if (oldPath == null) {
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    deleteFileQuietly(oldPath, itemId, "replaced image");
                }
            });
        } else {
            deleteFileQuietly(oldPath, itemId, "replaced image");
        }
    }

    private void scheduleFileCleanupOnRollback(Path newlyWrittenPath, Long itemId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status != TransactionSynchronization.STATUS_COMMITTED) {
                    deleteFileQuietly(newlyWrittenPath, itemId, "rolled-back upload");
                }
            }
        });
    }

    private void deleteFileQuietly(Path path, Long itemId, String context) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ex) {
            log.warn("Could not clean up {} for itemId={}: {}", context, itemId, ex.getMessage());
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
