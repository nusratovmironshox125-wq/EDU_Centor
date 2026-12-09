package uz.educentor.notification.notification.dto;

import uz.educentor.notification.notification.entity.NotificationChannel;
import uz.educentor.notification.notification.entity.NotificationType;

import java.util.Set;
import java.util.UUID;

/**
 * A message for one user over the wanted channels. {@code NotificationPlanner} drops channels the user can not
 * be reached on (no Telegram link, no email).
 */
public record NotificationRequest(UUID userId, NotificationType type, String title, String body,
                                  Set<NotificationChannel> channels) {

    public NotificationRequest {
        channels = Set.copyOf(channels);
    }
}
