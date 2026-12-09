package uz.educentor.common.messaging;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;

/**
 * Row of {@code outbox_deliveries}: one outbox event on its way to one receiving service. The relay delivers the
 * rows of a receiver in {@code id} order, so that receiver sees events in the order they were stored.
 */
@Getter
@Entity
@Table(name = "outbox_deliveries")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OutboxDelivery {

    /** {@code last_error} column length. */
    static final int MAX_ERROR_LENGTH = 1000;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false, updatable = false)
    private OutboxEvent event;

    @Column(name = "target_service", nullable = false, updatable = false)
    private String targetService;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private DeliveryStatus status;

    @Column(name = "attempts", nullable = false)
    private int attempts;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt;

    @Column(name = "last_error")
    private String lastError;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "sent_at")
    private Instant sentAt;

    public OutboxDelivery(OutboxEvent event, String targetService, Instant now) {
        this.event = Objects.requireNonNull(event, "event");
        this.targetService = Objects.requireNonNull(targetService, "targetService");
        this.status = DeliveryStatus.PENDING;
        this.nextAttemptAt = now;
        this.createdAt = now;
    }

    public boolean isDue(Instant now) {
        return !nextAttemptAt.isAfter(now);
    }

    public void markSent(Instant now) {
        attempts++;
        status = DeliveryStatus.SENT;
        sentAt = now;
        lastError = null;
    }

    /** One more failed attempt; the relay tries again at {@code nextAttempt}. */
    public void retryAt(Instant nextAttempt, String error) {
        attempts++;
        nextAttemptAt = nextAttempt;
        lastError = truncate(error);
    }

    /** Gives up on this delivery; the next events of the same receiver go on. */
    public void markFailed(String error) {
        attempts++;
        status = DeliveryStatus.FAILED;
        lastError = truncate(error);
    }

    private static String truncate(String error) {
        if (error == null || error.length() <= MAX_ERROR_LENGTH) {
            return error;
        }
        return error.substring(0, MAX_ERROR_LENGTH);
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof OutboxDelivery that && id != null && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
