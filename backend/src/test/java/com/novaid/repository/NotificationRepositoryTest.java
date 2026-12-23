package com.novaid.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.novaid.entity.Notification;
import com.novaid.entity.NotificationType;
import com.novaid.entity.Role;
import com.novaid.entity.User;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@ActiveProfiles("test")
class NotificationRepositoryTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Test
    void readUnreadCountsMarkAllAndDeleteReadMaintainStrictOwnerIsolation() {
        User alice = persistUser("alice.notif@novaid.io", "Alice");
        User bob = persistUser("bob.notif@novaid.io", "Bob");

        persistNotification(alice, NotificationType.RECOVERY_REQUEST, "Unread Alice", false);
        persistNotification(alice, NotificationType.SYSTEM, "Read Alice", true);
        persistNotification(bob, NotificationType.LOST_MODE, "Read Bob", true);
        persistNotification(bob, NotificationType.SYSTEM, "Unread Bob", false);

        entityManager.flush();
        entityManager.clear();

        assertThat(notificationRepository.countByUserIdAndReadFalse(alice.getId())).isEqualTo(1L);
        assertThat(notificationRepository.countByUserIdAndReadTrue(alice.getId())).isEqualTo(1L);
        assertThat(notificationRepository.findByUserIdAndRead(alice.getId(), false, PageRequest.of(0, 10))
                .getTotalElements()).isEqualTo(1L);

        int deletedAlice = notificationRepository.deleteReadByUserId(alice.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(deletedAlice).isEqualTo(1);
        assertThat(notificationRepository.countByUserIdAndReadFalse(alice.getId())).isEqualTo(1L);
        assertThat(notificationRepository.countByUserIdAndReadTrue(alice.getId())).isZero();

        // Bob's read and unread notifications must remain completely intact
        assertThat(notificationRepository.countByUserIdAndReadTrue(bob.getId())).isEqualTo(1L);
        assertThat(notificationRepository.countByUserIdAndReadFalse(bob.getId())).isEqualTo(1L);

        int markedBob = notificationRepository.markAllAsReadByUserId(bob.getId(), Instant.now());
        assertThat(markedBob).isEqualTo(1);
        assertThat(notificationRepository.countByUserIdAndReadFalse(bob.getId())).isZero();
    }

    private User persistUser(String email, String name) {
        User user = new User();
        user.setFullName(name);
        user.setEmail(email);
        user.setPassword("$2a$12$dummyHashForNotificationRepoTest000000000000000000");
        user.setRole(Role.USER);
        user.setActive(true);
        return userRepository.save(user);
    }

    private Notification persistNotification(User owner, NotificationType type, String title, boolean read) {
        Notification notification = new Notification();
        notification.setUser(owner);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage("Notification test payload.");
        notification.setRead(read);
        if (read) {
            notification.setReadAt(Instant.now());
        }
        return notificationRepository.save(notification);
    }
}
