package com.novaid.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.novaid.dto.NotificationResponse;
import com.novaid.dto.UnreadCountResponse;
import com.novaid.entity.Notification;
import com.novaid.entity.NotificationType;
import com.novaid.entity.Role;
import com.novaid.entity.User;
import com.novaid.exception.BadRequestException;
import com.novaid.exception.ResourceNotFoundException;
import com.novaid.exception.UnauthorizedOperationException;
import com.novaid.repository.NotificationRepository;
import com.novaid.repository.UserRepository;
import com.novaid.service.impl.NotificationServiceImpl;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class NotificationServiceImplTest {

    private NotificationRepository notificationRepository;
    private UserRepository userRepository;
    private NotificationServiceImpl notificationService;
    private User owner;
    private User otherUser;

    @BeforeEach
    void setUp() {
        notificationRepository = mock(NotificationRepository.class);
        userRepository = mock(UserRepository.class);
        notificationService = new NotificationServiceImpl(notificationRepository, userRepository);

        owner = new User();
        ReflectionTestUtils.setField(owner, "id", 1L);
        owner.setEmail("alex@novaid.io");
        owner.setRole(Role.USER);
        owner.setActive(true);

        otherUser = new User();
        ReflectionTestUtils.setField(otherUser, "id", 2L);
        otherUser.setEmail("marcus@novaid.io");
        otherUser.setRole(Role.USER);
        otherUser.setActive(true);
    }

    @Test
    void markAsReadEnforcesOwnershipAndSetsReadTimestamp() {
        Notification notification = new Notification();
        ReflectionTestUtils.setField(notification, "id", 44L);
        notification.setUser(owner);
        notification.setType(NotificationType.RECOVERY_REQUEST);
        notification.setTitle("New Recovery Request");
        notification.setMessage("Finder submitted a report.");
        notification.setRead(false);

        when(userRepository.findByEmailIgnoreCase("alex@novaid.io")).thenReturn(Optional.of(owner));
        when(userRepository.findByEmailIgnoreCase("marcus@novaid.io")).thenReturn(Optional.of(otherUser));
        when(notificationRepository.findById(44L)).thenReturn(Optional.of(notification));
        when(notificationRepository.findById(999L)).thenReturn(Optional.empty());
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThatThrownBy(() -> notificationService.markAsRead("marcus@novaid.io", 44L))
                .isInstanceOf(UnauthorizedOperationException.class);
        assertThatThrownBy(() -> notificationService.markAsRead("alex@novaid.io", 999L))
                .isInstanceOf(ResourceNotFoundException.class);

        NotificationResponse updated = notificationService.markAsRead("alex@novaid.io", 44L);
        assertThat(updated.read()).isTrue();
        assertThat(updated.readAt()).isNotNull();
    }

    @Test
    void unreadCountMarkAllAndPaginationValidationWorkCorrectly() {
        when(userRepository.findByEmailIgnoreCase("alex@novaid.io")).thenReturn(Optional.of(owner));
        when(notificationRepository.countByUserIdAndReadFalse(1L)).thenReturn(3L);
        when(notificationRepository.markAllAsReadByUserId(eq(1L), any())).thenReturn(3);

        UnreadCountResponse count = notificationService.getUnreadCount("alex@novaid.io");
        assertThat(count.unreadCount()).isEqualTo(3L);

        int marked = notificationService.markAllAsRead("alex@novaid.io");
        assertThat(marked).isEqualTo(3);
        verify(notificationRepository).markAllAsReadByUserId(eq(1L), any());

        assertThatThrownBy(() -> notificationService.listMyNotifications("alex@novaid.io", null, -1, 10, "desc"))
                .isInstanceOf(BadRequestException.class);
        assertThatThrownBy(() -> notificationService.listMyNotifications("alex@novaid.io", null, 0, 10, "sideways"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void clearReadNotificationsDeletesOnlyCallerReadItems() {
        when(userRepository.findByEmailIgnoreCase("alex@novaid.io")).thenReturn(Optional.of(owner));
        when(notificationRepository.deleteReadByUserId(1L)).thenReturn(4);

        int deleted = notificationService.clearReadNotifications("ALEX@novaid.io");
        assertThat(deleted).isEqualTo(4);
        verify(notificationRepository).deleteReadByUserId(1L);
    }
}
