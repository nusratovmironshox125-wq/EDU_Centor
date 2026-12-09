package uz.educentor.notification.notification.dto;

import uz.educentor.notification.notification.entity.NotificationType;

import java.time.Instant;
import java.util.UUID;

public record NotificationResponse(UUID id, NotificationType type, String title, String body, Instant createdAt,
                                   Instant readAt) {
}
