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
import com.novaid.repository.DigitalItemRepository.ItemStatusCount;
import com.novaid.repository.NotificationRepository;
import com.novaid.repository.RecoveryRequestRepository;
import com.novaid.repository.RecoveryRequestRepository.RecoveryStatusCount;
import com.novaid.repository.UserRepository;
import com.novaid.service.DashboardService;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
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

        Map<ItemStatus, Long> itemCounts = new EnumMap<>(ItemStatus.class);
        long totalItems = 0L;
        for (ItemStatusCount row : itemRepository.countStatusBreakdownByOwnerId(ownerId)) {
            itemCounts.put(row.getStatus(), row.getTotal());
            totalItems += row.getTotal();
        }
        long activeItems = itemCounts.getOrDefault(ItemStatus.ACTIVE, 0L);
        long lostItems = itemRepository.countLostByOwnerId(ownerId);
        long recoveredItems = itemCounts.getOrDefault(ItemStatus.RECOVERED, 0L);

        Map<RecoveryStatus, Long> recoveryCounts = new EnumMap<>(RecoveryStatus.class);
        for (RecoveryStatusCount row : recoveryRequestRepository.countStatusBreakdownByOwnerId(ownerId)) {
            recoveryCounts.put(row.getStatus(), row.getTotal());
        }
        long pending = recoveryCounts.getOrDefault(RecoveryStatus.PENDING, 0L);
        long accepted = recoveryCounts.getOrDefault(RecoveryStatus.ACCEPTED, 0L);
        long inProgress = recoveryCounts.getOrDefault(RecoveryStatus.IN_PROGRESS, 0L);
        long recovered = recoveryCounts.getOrDefault(RecoveryStatus.RECOVERED, 0L);
        long rejected = recoveryCounts.getOrDefault(RecoveryStatus.REJECTED, 0L);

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
