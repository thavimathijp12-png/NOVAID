package com.novaid.service.impl;

import com.novaid.config.AppProperties;
import com.novaid.dto.PagedResponse;
import com.novaid.dto.PublicRecoverySubmissionResponse;
import com.novaid.dto.RecoveryRequestResponse;
import com.novaid.dto.SubmitRecoveryRequest;
import com.novaid.dto.UpdateRecoveryStatusRequest;
import com.novaid.entity.DigitalItem;
import com.novaid.entity.ItemStatus;
import com.novaid.entity.NotificationType;
import com.novaid.entity.RecoveryRequest;
import com.novaid.entity.RecoveryStatus;
import com.novaid.entity.User;
import com.novaid.exception.BadRequestException;
import com.novaid.exception.DuplicateResourceException;
import com.novaid.exception.RateLimitExceededException;
import com.novaid.exception.ResourceNotFoundException;
import com.novaid.exception.UnauthorizedOperationException;
import com.novaid.repository.DigitalItemRepository;
import com.novaid.repository.RecoveryRequestRepository;
import com.novaid.repository.RecoveryRequestSpecifications;
import com.novaid.repository.UserRepository;
import com.novaid.service.ActivityLogService;
import com.novaid.service.NotificationService;
import com.novaid.service.RecoveryRequestService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RecoveryRequestServiceImpl implements RecoveryRequestService {

    private static final Logger log = LoggerFactory.getLogger(RecoveryRequestServiceImpl.class);
    private static final Pattern PUBLIC_TOKEN_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]{4,64}$");
    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of("createdAt", "updatedAt", "status");
    private static final Map<RecoveryStatus, Set<RecoveryStatus>> ALLOWED_TRANSITIONS = buildTransitions();

    private final RecoveryRequestRepository recoveryRequestRepository;
    private final DigitalItemRepository itemRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final ActivityLogService activityLogService;
    private final AppProperties appProperties;

    public RecoveryRequestServiceImpl(
            RecoveryRequestRepository recoveryRequestRepository,
            DigitalItemRepository itemRepository,
            UserRepository userRepository,
            NotificationService notificationService,
            ActivityLogService activityLogService,
            AppProperties appProperties) {
        this.recoveryRequestRepository = recoveryRequestRepository;
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.activityLogService = activityLogService;
        this.appProperties = appProperties;
    }

    @Override
    @Transactional
    public PublicRecoverySubmissionResponse submitPublicRecoveryRequest(SubmitRecoveryRequest request) {
        String rawToken = request.publicToken() == null ? "" : request.publicToken().trim();
        if (!PUBLIC_TOKEN_PATTERN.matcher(rawToken).matches()) {
            throw new BadRequestException("Invalid QR token format.");
        }

        DigitalItem item = itemRepository.findByPublicToken(rawToken)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Unable to locate an active item for this NOVAID QR code."));

        if (item.getStatus() == ItemStatus.ARCHIVED) {
            throw new BadRequestException("This item is archived and not accepting recovery requests.");
        }

        String normalizedEmail = request.finderEmail().trim().toLowerCase(Locale.ROOT);
        String normalizedName = request.finderName().trim();
        String normalizedMessage = request.message().trim();
        String fingerprint = computeSubmissionFingerprint(item.getId(), normalizedEmail, normalizedMessage);

        enforceAntiSpamPolicy(item.getId(), normalizedEmail, fingerprint);

        RecoveryRequest recovery = new RecoveryRequest();
        recovery.setItem(item);
        recovery.setOwner(item.getOwner());
        recovery.setSubmittedPublicToken(item.getPublicToken());
        recovery.setFinderName(normalizedName);
        recovery.setFinderEmail(normalizedEmail);
        recovery.setFinderPhone(trimToNull(request.finderPhone()));
        recovery.setFoundLocation(trimToNull(request.foundLocation()));
        recovery.setMessage(normalizedMessage);
        recovery.setSubmissionFingerprint(fingerprint);
        recovery.setStatus(RecoveryStatus.PENDING);

        RecoveryRequest saved = recoveryRequestRepository.save(recovery);
        String locationSuffix = saved.getFoundLocation() != null
                ? " at " + saved.getFoundLocation()
                : "";
        notificationService.createNotification(
                item.getOwner(),
                NotificationType.RECOVERY_REQUEST,
                "New Recovery Request Received",
                normalizedName + " submitted a recovery report for \"" + item.getName() + "\"" + locationSuffix + ".",
                item.getId(),
                saved.getId());
        activityLogService.record(
                "finder@public",
                null,
                "RECOVERY_REQUEST_SUBMITTED",
                item.getUniqueItemCode(),
                "Public QR scan resulted in recovery request #" + saved.getId() + ".");
        log.info("Submitted recovery request id={} itemId={} ownerId={}",
                saved.getId(), item.getId(), item.getOwner().getId());
        return PublicRecoverySubmissionResponse.from(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<RecoveryRequestResponse> listMyRecoveryRequests(
            String ownerEmail,
            String status,
            Long itemId,
            int page,
            int size,
            String sortBy,
            String sortDir) {
        User owner = findUserByEmail(ownerEmail);
        Pageable pageable = buildPageable(page, size, sortBy, sortDir);
        RecoveryStatus parsedStatus = parseOptionalStatus(status);

        Specification<RecoveryRequest> spec = RecoveryRequestSpecifications.ownedByWithFilters(
                owner.getId(), itemId, parsedStatus);

        Page<RecoveryRequestResponse> mapped = recoveryRequestRepository.findAll(spec, pageable)
                .map(RecoveryRequestResponse::from);
        return PagedResponse.from(mapped);
    }

    @Override
    @Transactional(readOnly = true)
    public RecoveryRequestResponse getMyRecoveryRequestById(String ownerEmail, Long requestId) {
        RecoveryRequest req = findOwnedRecoveryRequest(ownerEmail, requestId);
        return RecoveryRequestResponse.from(req);
    }

    @Override
    @Transactional
    public RecoveryRequestResponse updateRecoveryStatus(
            String ownerEmail, Long requestId, UpdateRecoveryStatusRequest request) {
        RecoveryRequest recovery = findOwnedRecoveryRequest(ownerEmail, requestId);
        RecoveryStatus currentStatus = recovery.getStatus();
        RecoveryStatus targetStatus = request.status();

        if (!ALLOWED_TRANSITIONS.getOrDefault(currentStatus, Set.of()).contains(targetStatus)) {
            throw new BadRequestException(
                    "Invalid recovery status transition from " + currentStatus + " to " + targetStatus + ".");
        }

        Instant now = Instant.now();
        recovery.setStatus(targetStatus);
        recovery.setReviewedAt(now);
        if (request.ownerNotes() != null) {
            recovery.setOwnerNotes(trimToNull(request.ownerNotes()));
        }

        switch (targetStatus) {
            case ACCEPTED -> {
                if (recovery.getAcceptedAt() == null) {
                    recovery.setAcceptedAt(now);
                }
            }
            case REJECTED -> recovery.setRejectedAt(now);
            case RECOVERED -> {
                recovery.setRecoveredAt(now);
                DigitalItem item = recovery.getItem();
                item.setStatus(ItemStatus.RECOVERED);
                item.setLostModeActive(false);
                item.setLostAt(null);
                itemRepository.save(item);
            }
            default -> {
                // IN_PROGRESS only updates status, reviewedAt, and optional ownerNotes
            }
        }

        RecoveryRequest saved = recoveryRequestRepository.save(recovery);
        notifyOwnerOfStatusChange(saved);
        activityLogService.record(
                saved.getOwner().getEmail(),
                saved.getOwner().getId(),
                "RECOVERY_STATUS_UPDATED",
                "REQ-" + saved.getId(),
                "Recovery request status transitioned from " + currentStatus + " to " + targetStatus + ".");
        log.info("Updated recovery request id={} status={} ownerId={}",
                saved.getId(), saved.getStatus(), saved.getOwner().getId());
        return RecoveryRequestResponse.from(saved);
    }

    private void notifyOwnerOfStatusChange(RecoveryRequest saved) {
        String itemName = saved.getItem().getName();
        NotificationType type;
        String title;
        String message;
        switch (saved.getStatus()) {
            case ACCEPTED -> {
                type = NotificationType.RECOVERY_STATUS;
                title = "Recovery Request Accepted";
                message = "You accepted recovery request #" + saved.getId() + " for \"" + itemName + "\".";
            }
            case REJECTED -> {
                type = NotificationType.RECOVERY_STATUS;
                title = "Recovery Request Rejected";
                message = "You rejected recovery request #" + saved.getId() + " for \"" + itemName + "\".";
            }
            case IN_PROGRESS -> {
                type = NotificationType.RECOVERY_STATUS;
                title = "Recovery Marked In Progress";
                message = "Recovery request #" + saved.getId() + " for \"" + itemName + "\" is now in progress.";
            }
            case RECOVERED -> {
                type = NotificationType.RECOVERY_COMPLETED;
                title = "Item Recovered Successfully";
                message = "\"" + itemName + "\" was marked as Recovered and Lost Mode was turned off.";
            }
            default -> {
                return;
            }
        }
        notificationService.createNotification(
                saved.getOwner(),
                type,
                title,
                message,
                saved.getItem().getId(),
                saved.getId());
    }

    private void enforceAntiSpamPolicy(Long itemId, String normalizedEmail, String fingerprint) {
        AppProperties.Recovery policy = appProperties.getRecovery();
        Instant now = Instant.now();

        int rateWindowMins = Math.max(1, policy.getRateLimitWindowMinutes());
        int maxPerItemWindow = Math.max(1, policy.getMaxSubmissionsPerItemWindow());
        long recentForItem = recoveryRequestRepository.countByItemIdAndCreatedAtAfter(
                itemId, now.minus(rateWindowMins, ChronoUnit.MINUTES));
        if (recentForItem >= maxPerItemWindow) {
            throw new RateLimitExceededException(
                    "Too many recovery requests submitted for this item recently. Please try again later.");
        }

        int cooldownMins = Math.max(1, policy.getDuplicateCooldownMinutes());
        boolean duplicateExists = recoveryRequestRepository
                .existsByItemIdAndSubmissionFingerprintAndCreatedAtAfter(
                        itemId, fingerprint, now.minus(cooldownMins, ChronoUnit.MINUTES));
        if (duplicateExists) {
            throw new DuplicateResourceException(
                    "A matching recovery request was already submitted recently.");
        }

        int maxPendingPerFinder = Math.max(1, policy.getMaxPendingPerFinder());
        long pendingCount = recoveryRequestRepository.countByItemIdAndFinderEmailIgnoreCaseAndStatus(
                itemId, normalizedEmail, RecoveryStatus.PENDING);
        if (pendingCount >= maxPendingPerFinder) {
            throw new RateLimitExceededException(
                    "Maximum number of pending recovery requests reached for this item and email.");
        }
    }

    private RecoveryRequest findOwnedRecoveryRequest(String ownerEmail, Long requestId) {
        User caller = findUserByEmail(ownerEmail);
        RecoveryRequest recovery = recoveryRequestRepository.findById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Recovery request not found."));
        if (!recovery.getOwner().getId().equals(caller.getId())) {
            throw new UnauthorizedOperationException("Access denied: you do not own this recovery request.");
        }
        return recovery;
    }

    private User findUserByEmail(String email) {
        String normalized = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        return userRepository.findByEmailIgnoreCase(normalized)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found."));
    }

    private Pageable buildPageable(int page, int size, String sortBy, String sortDir) {
        if (page < 0) {
            throw new BadRequestException("Page index must not be negative.");
        }
        if (size < 1 || size > 100) {
            throw new BadRequestException("Page size must be between 1 and 100.");
        }
        String field = (sortBy == null || sortBy.isBlank()) ? "createdAt" : sortBy.trim();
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

    private RecoveryStatus parseOptionalStatus(String status) {
        if (status == null || status.isBlank() || "ALL".equalsIgnoreCase(status.trim())) {
            return null;
        }
        return RecoveryStatus.fromValue(status);
    }

    private String computeSubmissionFingerprint(Long itemId, String email, String message) {
        String collapsedMessage = message.replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        String canonical = itemId + "|" + email + "|" + collapsedMessage;
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable.", ex);
        }
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static Map<RecoveryStatus, Set<RecoveryStatus>> buildTransitions() {
        Map<RecoveryStatus, Set<RecoveryStatus>> transitions = new EnumMap<>(RecoveryStatus.class);
        transitions.put(RecoveryStatus.PENDING,
                EnumSet.of(RecoveryStatus.ACCEPTED, RecoveryStatus.IN_PROGRESS, RecoveryStatus.REJECTED, RecoveryStatus.RECOVERED));
        transitions.put(RecoveryStatus.ACCEPTED,
                EnumSet.of(RecoveryStatus.IN_PROGRESS, RecoveryStatus.REJECTED, RecoveryStatus.RECOVERED));
        transitions.put(RecoveryStatus.IN_PROGRESS,
                EnumSet.of(RecoveryStatus.REJECTED, RecoveryStatus.RECOVERED));
        transitions.put(RecoveryStatus.RECOVERED, EnumSet.noneOf(RecoveryStatus.class));
        transitions.put(RecoveryStatus.REJECTED, EnumSet.noneOf(RecoveryStatus.class));
        return transitions;
    }
}
