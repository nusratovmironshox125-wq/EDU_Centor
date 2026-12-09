package uz.educentor.notification.notification.entity;

public enum NotificationStatus {
    /** Waiting for its sender. */
    PENDING,
    SENT,
    FAILED,
    /** Not delivered on purpose, for example no Telegram token configured (only logged). */
    SKIPPED
}
