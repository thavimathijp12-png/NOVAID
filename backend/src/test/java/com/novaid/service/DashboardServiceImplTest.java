package com.novaid.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.novaid.dto.DashboardSummaryResponse;
import com.novaid.entity.DigitalItem;
import com.novaid.entity.ItemCategory;
import com.novaid.entity.ItemStatus;
import com.novaid.entity.Notification;
import com.novaid.entity.NotificationType;
import com.novaid.entity.RecoveryStatus;
import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.exception.ResourceNotFoundException;
import com.novaid.repository.DigitalItemRepository;
import com.novaid.repository.DigitalItemRepository.ItemStatusCount;
import com.novaid.repository.NotificationRepository;
import com.novaid.repository.RecoveryRequestRepository;
import com.novaid.repository.RecoveryRequestRepository.RecoveryStatusCount;
import com.novaid.repository.UserRepository;
import com.novaid.service.impl.DashboardServiceImpl;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class DashboardServiceImplTest {

    private UserRepository userRepository;
    private DigitalItemRepository itemRepository;
    private RecoveryRequestRepository recoveryRequestRepository;
    private NotificationRepository notificationRepository;
    private DashboardServiceImpl dashboardService;
    private User owner;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        itemRepository = mock(DigitalItemRepository.class);
        recoveryRequestRepository = mock(RecoveryRequestRepository.class);
        notificationRepository = mock(NotificationRepository.class);
        dashboardService = new DashboardServiceImpl(
                userRepository, itemRepository, recoveryRequestRepository, notificationRepository);

        owner = new User();
        ReflectionTestUtils.setField(owner, "id", 10L);
        owner.setFullName("Alex Mercer");
        owner.setEmail("alex@novaid.io");
        owner.setRole(Role.USER);
    }

    @Test
    void getOwnerSummaryUsesGroupByAggregatesAndDefaultsAbsentStatusesToZero() {
        when(userRepository.findByEmailIgnoreCase("alex@novaid.io")).thenReturn(Optional.of(owner));

        when(itemRepository.countStatusBreakdownByOwnerId(10L)).thenReturn(List.of(
                itemStatusCount(ItemStatus.ACTIVE, 3L),
                itemStatusCount(ItemStatus.RECOVERED, 1L),
                itemStatusCount(ItemStatus.ARCHIVED, 2L)));
        when(itemRepository.countLostByOwnerId(10L)).thenReturn(1L);

        when(recoveryRequestRepository.countStatusBreakdownByOwnerId(10L)).thenReturn(List.of(
                recoveryStatusCount(RecoveryStatus.PENDING, 2L),
                recoveryStatusCount(RecoveryStatus.IN_PROGRESS, 1L),
                recoveryStatusCount(RecoveryStatus.REJECTED, 4L)));

        when(notificationRepository.countByUserIdAndReadFalse(10L)).thenReturn(5L);

        DigitalItem recentItem = new DigitalItem();
        ReflectionTestUtils.setField(recentItem, "id", 101L);
        recentItem.setOwner(owner);
        recentItem.setUniqueItemCode("NVD-LP-101010");
        recentItem.setPublicToken("nvq_101010");
        recentItem.setName("MacBook Pro");
        recentItem.setCategory(ItemCategory.LAPTOPS);
        recentItem.setBrand("Apple");
        recentItem.setModel("M3");
        recentItem.setDescription("Work laptop.");
        when(itemRepository.findTop5ByOwnerIdOrderByCreatedAtDesc(10L)).thenReturn(List.of(recentItem));

        Notification alert = new Notification();
        ReflectionTestUtils.setField(alert, "id", 201L);
        alert.setUser(owner);
        alert.setType(NotificationType.RECOVERY_REQUEST);
        alert.setTitle("New Report");
        alert.setMessage("Found near desk.");
        when(notificationRepository.findTop5ByUserIdOrderByCreatedAtDesc(10L)).thenReturn(List.of(alert));

        DashboardSummaryResponse summary = dashboardService.getOwnerSummary("  ALEX@NovAid.IO ");

        assertThat(summary.totalItems()).isEqualTo(6L);
        assertThat(summary.activeItems()).isEqualTo(3L);
        assertThat(summary.lostItems()).isEqualTo(1L);
        assertThat(summary.recoveredItems()).isEqualTo(1L);
        assertThat(summary.pendingRecoveryRequests()).isEqualTo(2L);
        assertThat(summary.unreadNotifications()).isEqualTo(5L);
        assertThat(summary.recoveryBreakdown().pending()).isEqualTo(2L);
        assertThat(summary.recoveryBreakdown().accepted()).isZero();
        assertThat(summary.recoveryBreakdown().inProgress()).isEqualTo(1L);
        assertThat(summary.recoveryBreakdown().recovered()).isZero();
        assertThat(summary.recoveryBreakdown().rejected()).isEqualTo(4L);
        assertThat(summary.recentItems()).hasSize(1);
        assertThat(summary.recentActivity()).hasSize(1);

        verify(itemRepository, never()).countByOwnerId(any());
        verify(itemRepository, never()).countByOwnerIdAndStatus(any(), any());
        verify(recoveryRequestRepository, never()).countByOwnerIdAndStatus(any(), any());
    }

    @Test
    void getOwnerSummaryThrowsWhenAuthenticatedUserDoesNotExist() {
        when(userRepository.findByEmailIgnoreCase("missing@novaid.io")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> dashboardService.getOwnerSummary("missing@novaid.io"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private ItemStatusCount itemStatusCount(ItemStatus status, long total) {
        return new ItemStatusCount() {
            @Override
            public ItemStatus getStatus() {
                return status;
            }

            @Override
            public long getTotal() {
                return total;
            }
        };
    }

    private RecoveryStatusCount recoveryStatusCount(RecoveryStatus status, long total) {
        return new RecoveryStatusCount() {
            @Override
            public RecoveryStatus getStatus() {
                return status;
            }

            @Override
            public long getTotal() {
                return total;
            }
        };
    }
}
