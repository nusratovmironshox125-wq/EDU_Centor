package uz.educentor.notification.notification.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import uz.educentor.notification.notification.dto.NotificationRequest;
import uz.educentor.notification.notification.dto.NotificationResponse;
import uz.educentor.notification.notification.entity.Notification;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NotificationService {

    /** Stores one row per channel; senders run after the transaction commits. */
    List<UUID> create(List<NotificationRequest> requests);

    /** In-app messages of the current user, newest first. */
    Page<NotificationResponse> mine(boolean unreadOnly, Pageable pageable);

    long unreadCount();

    /** Current user's own message only. */
    NotificationResponse markRead(UUID id);

    Optional<Notification> find(UUID id);

    void markSent(UUID id);

    void markSkipped(UUID id, String reason);

    void markFailed(UUID id, String error);
}
