package com.novaid.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.novaid.dto.DashboardSummaryResponse;
import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.repository.DigitalItemRepository;
import com.novaid.repository.NotificationRepository;
import com.novaid.repository.RecoveryRequestRepository;
import com.novaid.repository.UserRepository;
import com.novaid.service.impl.DashboardServiceImpl;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class DashboardServiceEdgeCasesTest {

    @Test
    void returnsAllZeroMetricsAndEmptyListsForNewUserWithNoItemsOrNotifications() {
        UserRepository userRepository = mock(UserRepository.class);
        DigitalItemRepository itemRepository = mock(DigitalItemRepository.class);
        RecoveryRequestRepository recoveryRequestRepository = mock(RecoveryRequestRepository.class);
        NotificationRepository notificationRepository = mock(NotificationRepository.class);

        DashboardServiceImpl service = new DashboardServiceImpl(
                userRepository, itemRepository, recoveryRequestRepository, notificationRepository);

        User newbie = new User();
        ReflectionTestUtils.setField(newbie, "id", 99L);
        newbie.setEmail("newbie@novaid.io");
        newbie.setRole(Role.USER);

        when(userRepository.findByEmailIgnoreCase("newbie@novaid.io")).thenReturn(Optional.of(newbie));
        when(itemRepository.countStatusBreakdownByOwnerId(99L)).thenReturn(List.of());
        when(itemRepository.countLostByOwnerId(99L)).thenReturn(0L);
        when(recoveryRequestRepository.countStatusBreakdownByOwnerId(99L)).thenReturn(List.of());
        when(notificationRepository.countByUserIdAndReadFalse(99L)).thenReturn(0L);
        when(itemRepository.findTop5ByOwnerIdOrderByCreatedAtDesc(99L)).thenReturn(List.of());
        when(notificationRepository.findTop5ByUserIdOrderByCreatedAtDesc(99L)).thenReturn(List.of());

        DashboardSummaryResponse summary = service.getOwnerSummary("  Newbie@Novaid.IO ");

        assertThat(summary.totalItems()).isZero();
        assertThat(summary.activeItems()).isZero();
        assertThat(summary.lostItems()).isZero();
        assertThat(summary.recoveredItems()).isZero();
        assertThat(summary.pendingRecoveryRequests()).isZero();
        assertThat(summary.unreadNotifications()).isZero();
        assertThat(summary.recentItems()).isEmpty();
        assertThat(summary.recentActivity()).isEmpty();
    }
}
