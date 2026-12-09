package uz.educentor.notification.delivery;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import uz.educentor.notification.config.AsyncConfig;
import uz.educentor.notification.notification.entity.NotificationChannel;
import uz.educentor.notification.notification.service.NotificationService;

import java.util.UUID;

/**
 * In-app messages are delivered by being stored; the app lists them with {@code GET /notifications}.
 */
@Component
@RequiredArgsConstructor
public class InAppSender implements NotificationSender {

    private final NotificationService notifications;

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.IN_APP;
    }

    @Override
    public boolean canReach(UUID userId) {
        return true;
    }

    @Override
    @Async(AsyncConfig.EXECUTOR)
    public void deliver(UUID notificationId) {
        notifications.markSent(notificationId);
    }
}
