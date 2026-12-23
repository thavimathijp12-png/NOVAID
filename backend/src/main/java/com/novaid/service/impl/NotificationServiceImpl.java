package com.novaid.service.impl;

import com.novaid.dto.NotificationResponse;
import com.novaid.dto.PagedResponse;
import com.novaid.dto.UnreadCountResponse;
import com.novaid.entity.Notification;
import com.novaid.entity.NotificationType;
import com.novaid.entity.User;
import com.novaid.exception.BadRequestException;
import com.novaid.exception.ResourceNotFoundException;
import com.novaid.exception.UnauthorizedOperationException;
import com.novaid.repository.NotificationRepository;
import com.novaid.repository.UserRepository;
import com.novaid.service.NotificationService;
import java.time.Instant;
import java.util.Locale;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationServiceImpl(
            NotificationRepository notificationRepository,
            UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public void createNotification(
            User recipient,
            NotificationType type,
            String title,
            String message,
            Long relatedItemId,
            Long relatedRequestId) {
        Notification notification = new Notification();
        notification.setUser(recipient);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setRelatedItemId(relatedItemId);
        notification.setRelatedRequestId(relatedRequestId);
        notification.setRead(false);
        notificationRepository.save(notification);
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponse<NotificationResponse> listMyNotifications(
            String ownerEmail, Boolean unreadOnly, int page, int size, String sortDir) {
        User owner = findUserByEmail(ownerEmail);
        Pageable pageable = buildPageable(page, size, sortDir);

        Page<Notification> result = Boolean.TRUE.equals(unreadOnly)
                ? notificationRepository.findByUserIdAndRead(owner.getId(), false, pageable)
                : notificationRepository.findByUserId(owner.getId(), pageable);

        return PagedResponse.from(result.map(NotificationResponse::from));
    }

    @Override
    @Transactional(readOnly = true)
    public UnreadCountResponse getUnreadCount(String ownerEmail) {
        User owner = findUserByEmail(ownerEmail);
        return new UnreadCountResponse(notificationRepository.countByUserIdAndReadFalse(owner.getId()));
    }

    @Override
    @Transactional
    public NotificationResponse markAsRead(String ownerEmail, Long notificationId) {
        User caller = findUserByEmail(ownerEmail);
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found."));

        if (!notification.getUser().getId().equals(caller.getId())) {
            throw new UnauthorizedOperationException(
                    "Access denied: you do not own this notification.");
        }

        if (!notification.isRead()) {
            notification.setRead(true);
            notification.setReadAt(Instant.now());
            notification = notificationRepository.save(notification);
        }
        return NotificationResponse.from(notification);
    }

    @Override
    @Transactional
    public int markAllAsRead(String ownerEmail) {
        User caller = findUserByEmail(ownerEmail);
        return notificationRepository.markAllAsReadByUserId(caller.getId(), Instant.now());
    }

    @Override
    @Transactional
    public int clearReadNotifications(String ownerEmail) {
        User caller = findUserByEmail(ownerEmail);
        return notificationRepository.deleteReadByUserId(caller.getId());
    }

    private User findUserByEmail(String email) {
        String normalized = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
        return userRepository.findByEmailIgnoreCase(normalized)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found."));
    }

    private Pageable buildPageable(int page, int size, String sortDir) {
        if (page < 0) {
            throw new BadRequestException("Page index must not be negative.");
        }
        if (size < 1 || size > 100) {
            throw new BadRequestException("Page size must be between 1 and 100.");
        }
        Sort.Direction direction;
        if (sortDir == null || sortDir.isBlank() || "desc".equalsIgnoreCase(sortDir.trim())) {
            direction = Sort.Direction.DESC;
        } else if ("asc".equalsIgnoreCase(sortDir.trim())) {
            direction = Sort.Direction.ASC;
        } else {
            throw new BadRequestException("Unsupported sort direction: " + sortDir);
        }
        return PageRequest.of(page, size, Sort.by(direction, "createdAt"));
    }
}
