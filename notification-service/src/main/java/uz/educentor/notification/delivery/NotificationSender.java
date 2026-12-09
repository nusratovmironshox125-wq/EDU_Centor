package uz.educentor.notification.delivery;

import uz.educentor.notification.notification.entity.NotificationChannel;

import java.util.UUID;

/**
 * Delivers stored notifications over one channel. A new channel is a new implementation (OCP).
 * Implementations run {@link #deliver} asynchronously on the notification executor.
 */
public interface NotificationSender {

    NotificationChannel channel();

    /** Whether the user can be reached on this channel at all (linked Telegram chat, email address). */
    boolean canReach(UUID userId);

    /** Sends the stored notification and records the outcome on it. Never throws. */
    void deliver(UUID notificationId);
}
