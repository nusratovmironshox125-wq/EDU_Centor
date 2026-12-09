package uz.educentor.notification.delivery;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import uz.educentor.notification.config.AsyncConfig;
import uz.educentor.notification.notification.entity.Notification;
import uz.educentor.notification.notification.entity.NotificationChannel;
import uz.educentor.notification.notification.service.NotificationService;
import uz.educentor.notification.telegram.client.TelegramClient;
import uz.educentor.notification.telegram.service.TelegramLinkService;

import java.util.Optional;
import java.util.UUID;

/**
 * Sends to the user's linked Telegram chat. Without a bot token the client only logs (status SKIPPED).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TelegramSender implements NotificationSender {

    private final NotificationService notifications;
    private final TelegramLinkService links;
    private final TelegramClient client;

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.TELEGRAM;
    }

    @Override
    public boolean canReach(UUID userId) {
        return links.chatIdOf(userId).isPresent();
    }

    @Override
    @Async(AsyncConfig.EXECUTOR)
    public void deliver(UUID notificationId) {
        Optional<Notification> found = notifications.find(notificationId);
        if (found.isEmpty()) {
            return;
        }
        Notification notification = found.get();
        Optional<Long> chatId = links.chatIdOf(notification.getUserId());
        if (chatId.isEmpty()) {
            notifications.markSkipped(notificationId, "Telegram is not linked");
            return;
        }
        try {
            boolean delivered = client.sendMessage(chatId.get(), notification.getTitle() + "\n\n"
                    + notification.getBody());
            if (delivered) {
                notifications.markSent(notificationId);
            } else {
                notifications.markSkipped(notificationId, "No Telegram bot token, message only logged");
            }
        } catch (RuntimeException ex) {
            log.warn("Telegram message {} failed: {}", notificationId, ex.getMessage());
            notifications.markFailed(notificationId, ex.getMessage());
        }
    }
}
