package com.novaid.service.impl;

import com.novaid.dto.DashboardSummaryResponse;
import com.novaid.dto.DashboardSummaryResponse.RecoveryBreakdown;
import com.novaid.dto.ItemResponse;
import com.novaid.dto.NotificationResponse;
import com.novaid.entity.ItemStatus;
import com.novaid.entity.RecoveryStatus;
import com.novaid.entity.User;
import com.novaid.exception.ResourceNotFoundException;
import com.novaid.repository.DigitalItemRepository;
import com.novaid.repository.NotificationRepository;
import com.novaid.repository.RecoveryRequestRepository;
import com.novaid.repository.UserRepository;
import com.novaid.service.DashboardService;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardServiceImpl implements DashboardService {

    private final UserRepository userRepository;
    private final DigitalItemRepository itemRepository;
    private final RecoveryRequestRepository recoveryRequestRepository;
    private final NotificationRepository notificationRepository;

    public DashboardServiceImpl(
            UserRepository userRepository,
            DigitalItemRepository itemRepository,
            RecoveryRequestRepository recoveryRequestRepository,
            NotificationRepository notificationRepository) {
        this.userRepository = userRepository;
        this.itemRepository = itemRepository;
        this.recoveryRequestRepository = recoveryRequestRepository;
        this.notificationRepository = notificationRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardSummaryResponse getOwnerSummary(String ownerEmail) {
        String normalized = ownerEmail == null ? "" : ownerEmail.trim().toLowerCase(Locale.ROOT);
        User owner = userRepository.findByEmailIgnoreCase(normalized)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found."));
        Long ownerId = owner.getId();

        long totalItems = itemRepository.countByOwnerId(ownerId);
        long activeItems = itemRepository.countByOwnerIdAndStatus(ownerId, ItemStatus.ACTIVE);
        long lostItems = itemRepository.countLostByOwnerId(ownerId);
        long recoveredItems = itemRepository.countByOwnerIdAndStatus(ownerId, ItemStatus.RECOVERED);

        long pending = recoveryRequestRepository.countByOwnerIdAndStatus(ownerId, RecoveryStatus.PENDING);
        long accepted = recoveryRequestRepository.countByOwnerIdAndStatus(ownerId, RecoveryStatus.ACCEPTED);
        long inProgress = recoveryRequestRepository.countByOwnerIdAndStatus(ownerId, RecoveryStatus.IN_PROGRESS);
        long recovered = recoveryRequestRepository.countByOwnerIdAndStatus(ownerId, RecoveryStatus.RECOVERED);
        long rejected = recoveryRequestRepository.countByOwnerIdAndStatus(ownerId, RecoveryStatus.REJECTED);

        long unreadNotifications = notificationRepository.countByUserIdAndReadFalse(ownerId);

        List<ItemResponse> recentItems = itemRepository.findTop5ByOwnerIdOrderByCreatedAtDesc(ownerId)
                .stream()
                .map(ItemResponse::from)
                .toList();

        List<NotificationResponse> recentActivity = notificationRepository
                .findTop5ByUserIdOrderByCreatedAtDesc(ownerId)
                .stream()
                .map(NotificationResponse::from)
                .toList();

        return new DashboardSummaryResponse(
                totalItems,
                activeItems,
                lostItems,
                recoveredItems,
                pending,
                unreadNotifications,
                recentItems,
                recentActivity,
                new RecoveryBreakdown(pending, accepted, inProgress, recovered, rejected));
    }
}
