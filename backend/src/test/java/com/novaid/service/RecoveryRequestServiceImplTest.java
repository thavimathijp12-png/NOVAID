package com.novaid.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.novaid.config.AppProperties;
import com.novaid.dto.PublicRecoverySubmissionResponse;
import com.novaid.dto.RecoveryRequestResponse;
import com.novaid.dto.SubmitRecoveryRequest;
import com.novaid.dto.UpdateRecoveryStatusRequest;
import com.novaid.entity.DigitalItem;
import com.novaid.entity.ItemCategory;
import com.novaid.entity.ItemStatus;
import com.novaid.entity.NotificationType;
import com.novaid.entity.RecoveryRequest;
import com.novaid.entity.RecoveryStatus;
import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.exception.BadRequestException;
import com.novaid.exception.DuplicateResourceException;
import com.novaid.exception.RateLimitExceededException;
import com.novaid.exception.ResourceNotFoundException;
import com.novaid.exception.UnauthorizedOperationException;
import com.novaid.repository.DigitalItemRepository;
import com.novaid.repository.RecoveryRequestRepository;
import com.novaid.repository.UserRepository;
import com.novaid.service.impl.RecoveryRequestServiceImpl;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class RecoveryRequestServiceImplTest {

    private RecoveryRequestRepository recoveryRequestRepository;
    private DigitalItemRepository itemRepository;
    private UserRepository userRepository;
    private NotificationService notificationService;
    private ActivityLogService activityLogService;
    private RecoveryRequestServiceImpl recoveryService;

    private User owner;
    private User otherUser;
    private DigitalItem item;

    @BeforeEach
    void setUp() {
        recoveryRequestRepository = mock(RecoveryRequestRepository.class);
        itemRepository = mock(DigitalItemRepository.class);
        userRepository = mock(UserRepository.class);
        notificationService = mock(NotificationService.class);
        activityLogService = mock(ActivityLogService.class);

        AppProperties props = new AppProperties();
        props.getRecovery().setDuplicateCooldownMinutes(30);
        props.getRecovery().setMaxPendingPerFinder(3);
        props.getRecovery().setRateLimitWindowMinutes(15);
        props.getRecovery().setMaxSubmissionsPerItemWindow(10);

        recoveryService = new RecoveryRequestServiceImpl(
                recoveryRequestRepository,
                itemRepository,
                userRepository,
                notificationService,
                activityLogService,
                props);

        owner = new User();
        ReflectionTestUtils.setField(owner, "id", 1L);
        owner.setFullName("Alex Mercer");
        owner.setEmail("alex@novaid.io");
        owner.setRole(Role.USER);
        owner.setActive(true);

        otherUser = new User();
        ReflectionTestUtils.setField(otherUser, "id", 2L);
        otherUser.setFullName("Marcus Chen");
        otherUser.setEmail("marcus@novaid.io");
        otherUser.setRole(Role.USER);
        otherUser.setActive(true);

        item = new DigitalItem();
        ReflectionTestUtils.setField(item, "id", 100L);
        item.setOwner(owner);
        item.setUniqueItemCode("NVD-LP-123456");
        item.setPublicToken("nvq_8f4a9c2e71b04d3a92e1abcd");
        item.setName("MacBook Pro 14");
        item.setCategory(ItemCategory.LAPTOPS);
        item.setBrand("Apple");
        item.setModel("M3 Pro");
        item.setDescription("Space Black laptop");
        item.setStatus(ItemStatus.LOST);
        item.setLostModeActive(true);
        item.setLostAt(Instant.now().minusSeconds(3600));
    }

    @Test
    void submitPublicRecoveryRequestPersistsPendingRequestAndHidesOwnerPii() {
        when(itemRepository.findByPublicToken("nvq_8f4a9c2e71b04d3a92e1abcd"))
                .thenReturn(Optional.of(item));
        when(recoveryRequestRepository.countByItemIdAndCreatedAtAfter(eq(100L), any())).thenReturn(0L);
        when(recoveryRequestRepository.existsByItemIdAndSubmissionFingerprintAndCreatedAtAfter(
                eq(100L), any(), any())).thenReturn(false);
        when(recoveryRequestRepository.countByItemIdAndFinderEmailIgnoreCaseAndStatus(
                100L, "finder@example.com", RecoveryStatus.PENDING)).thenReturn(0L);
        when(recoveryRequestRepository.save(any(RecoveryRequest.class))).thenAnswer(inv -> {
            RecoveryRequest saved = inv.getArgument(0);
            ReflectionTestUtils.setField(saved, "id", 501L);
            return saved;
        });

        PublicRecoverySubmissionResponse res = recoveryService.submitPublicRecoveryRequest(
                new SubmitRecoveryRequest(
                        "nvq_8f4a9c2e71b04d3a92e1abcd",
                        " Jordan Reyes ",
                        " Finder@Example.COM ",
                        "+1 415 555 0199",
                        "Gate B14",
                        "Found your laptop at Gate B14 lounge."));

        assertThat(res.requestId()).isEqualTo(501L);
        assertThat(res.itemName()).isEqualTo("MacBook Pro 14");
        assertThat(res.uniqueItemCode()).isEqualTo("NVD-LP-123456");
        assertThat(res.status()).isEqualTo(RecoveryStatus.PENDING);
        verify(notificationService).createNotification(
                eq(owner),
                eq(NotificationType.RECOVERY_REQUEST),
                any(),
                any(),
                eq(100L),
                eq(501L));
        verify(activityLogService).record(
                eq("finder@public"),
                eq(null),
                eq("RECOVERY_REQUEST_SUBMITTED"),
                eq("NVD-LP-123456"),
                any());
    }

    @Test
    void enforcesAntiSpamDuplicateCooldownMaxPendingAndRateLimitPolicies() {
        when(itemRepository.findByPublicToken("nvq_8f4a9c2e71b04d3a92e1abcd"))
                .thenReturn(Optional.of(item));

        SubmitRecoveryRequest req = new SubmitRecoveryRequest(
                "nvq_8f4a9c2e71b04d3a92e1abcd",
                "Jordan Reyes",
                "finder@example.com",
                null,
                null,
                "Found your laptop at Gate B14 lounge.");

        // 1. Item rate limit reached
        when(recoveryRequestRepository.countByItemIdAndCreatedAtAfter(eq(100L), any())).thenReturn(10L);
        assertThatThrownBy(() -> recoveryService.submitPublicRecoveryRequest(req))
                .isInstanceOf(RateLimitExceededException.class);

        // 2. Duplicate within cooldown
        when(recoveryRequestRepository.countByItemIdAndCreatedAtAfter(eq(100L), any())).thenReturn(1L);
        when(recoveryRequestRepository.existsByItemIdAndSubmissionFingerprintAndCreatedAtAfter(
                eq(100L), any(), any())).thenReturn(true);
        assertThatThrownBy(() -> recoveryService.submitPublicRecoveryRequest(req))
                .isInstanceOf(DuplicateResourceException.class);

        // 3. Max pending per finder per item
        when(recoveryRequestRepository.existsByItemIdAndSubmissionFingerprintAndCreatedAtAfter(
                eq(100L), any(), any())).thenReturn(false);
        when(recoveryRequestRepository.countByItemIdAndFinderEmailIgnoreCaseAndStatus(
                100L, "finder@example.com", RecoveryStatus.PENDING)).thenReturn(3L);
        assertThatThrownBy(() -> recoveryService.submitPublicRecoveryRequest(req))
                .isInstanceOf(RateLimitExceededException.class);

        // 4. Archived item rejected
        item.setStatus(ItemStatus.ARCHIVED);
        assertThatThrownBy(() -> recoveryService.submitPublicRecoveryRequest(req))
                .isInstanceOf(BadRequestException.class);

        // 5. Unknown token rejected
        when(itemRepository.findByPublicToken("nvq_unknown_token")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> recoveryService.submitPublicRecoveryRequest(new SubmitRecoveryRequest(
                "nvq_unknown_token", "Jordan", "finder@example.com", null, null, "Found this item at desk.")))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void enforcesOwnershipAndValidatesStatusTransitionsWithTimestamps() {
        RecoveryRequest existing = new RecoveryRequest();
        ReflectionTestUtils.setField(existing, "id", 701L);
        existing.setItem(item);
        existing.setOwner(owner);
        existing.setFinderName("Jordan Reyes");
        existing.setFinderEmail("finder@example.com");
        existing.setMessage("Found near concourse");
        existing.setStatus(RecoveryStatus.PENDING);

        when(userRepository.findByEmailIgnoreCase("alex@novaid.io")).thenReturn(Optional.of(owner));
        when(userRepository.findByEmailIgnoreCase("marcus@novaid.io")).thenReturn(Optional.of(otherUser));
        when(recoveryRequestRepository.findById(701L)).thenReturn(Optional.of(existing));
        when(recoveryRequestRepository.save(any(RecoveryRequest.class))).thenAnswer(inv -> inv.getArgument(0));
        when(itemRepository.save(any(DigitalItem.class))).thenAnswer(inv -> inv.getArgument(0));

        // Cross-user access denied
        assertThatThrownBy(() -> recoveryService.getMyRecoveryRequestById("marcus@novaid.io", 701L))
                .isInstanceOf(UnauthorizedOperationException.class);
        assertThatThrownBy(() -> recoveryService.updateRecoveryStatus(
                "marcus@novaid.io", 701L, new UpdateRecoveryStatusRequest(RecoveryStatus.ACCEPTED, null)))
                .isInstanceOf(UnauthorizedOperationException.class);

        // Cannot transition to PENDING
        assertThatThrownBy(() -> recoveryService.updateRecoveryStatus(
                "alex@novaid.io", 701L, new UpdateRecoveryStatusRequest(RecoveryStatus.PENDING, null)))
                .isInstanceOf(BadRequestException.class);

        // Accept -> sets acceptedAt and reviewedAt
        RecoveryRequestResponse accepted = recoveryService.updateRecoveryStatus(
                "alex@novaid.io", 701L, new UpdateRecoveryStatusRequest(RecoveryStatus.ACCEPTED, "Verified"));
        assertThat(accepted.status()).isEqualTo(RecoveryStatus.ACCEPTED);
        assertThat(accepted.acceptedAt()).isNotNull();
        assertThat(accepted.reviewedAt()).isNotNull();
        assertThat(accepted.ownerNotes()).isEqualTo("Verified");

        // Recover -> sets recoveredAt and turns off Lost Mode on linked item
        RecoveryRequestResponse recovered = recoveryService.updateRecoveryStatus(
                "alex@novaid.io", 701L, new UpdateRecoveryStatusRequest(RecoveryStatus.RECOVERED, "Picked up"));
        assertThat(recovered.status()).isEqualTo(RecoveryStatus.RECOVERED);
        assertThat(recovered.recoveredAt()).isNotNull();
        assertThat(item.getStatus()).isEqualTo(ItemStatus.RECOVERED);
        assertThat(item.isLostModeActive()).isFalse();
        assertThat(item.getLostAt()).isNull();
        verify(itemRepository).save(item);

        // Terminal status RECOVERED cannot be changed
        assertThatThrownBy(() -> recoveryService.updateRecoveryStatus(
                "alex@novaid.io", 701L, new UpdateRecoveryStatusRequest(RecoveryStatus.REJECTED, null)))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void validatesPaginationSortAndRejectsMalformedPublicTokenSubmission() {
        when(userRepository.findByEmailIgnoreCase("alex@novaid.io")).thenReturn(Optional.of(owner));

        assertThatThrownBy(() -> recoveryService.submitPublicRecoveryRequest(new SubmitRecoveryRequest(
                "bad token!", "Jordan", "finder@example.com", null, null, "Found near reception.")))
                .isInstanceOf(BadRequestException.class);

        assertThatThrownBy(() -> recoveryService.listMyRecoveryRequests(
                "alex@novaid.io", null, null, -1, 10, "createdAt", "desc"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> recoveryService.listMyRecoveryRequests(
                "alex@novaid.io", null, null, 0, 101, "createdAt", "desc"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> recoveryService.listMyRecoveryRequests(
                "alex@novaid.io", null, null, 0, 10, "secret", "desc"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> recoveryService.listMyRecoveryRequests(
                "alex@novaid.io", "BOGUS_STATUS", null, 0, 10, "createdAt", "desc"))
                .isInstanceOf(BadRequestException.class);
    }
}
