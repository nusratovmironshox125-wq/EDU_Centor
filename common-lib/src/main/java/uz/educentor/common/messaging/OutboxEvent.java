package uz.educentor.common.messaging;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Row of {@code outbox_events}. The id equals the envelope's {@code eventId}.
 */
@Getter
@Entity
@Table(name = "outbox_events")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OutboxEvent {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "topic", nullable = false, updatable = false)
    private String topic;

    @Column(name = "message_key", nullable = false, updatable = false)
    private String messageKey;

    @Column(name = "event_type", nullable = false, updatable = false)
    private String eventType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "envelope", nullable = false, updatable = false)
    private String envelope;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    /** W3C traceparent of the request that stored the event; null when tracing is off. */
    @Column(name = "trace_parent", updatable = false)
    private String traceParent;

    public OutboxEvent(UUID id, String topic, String messageKey, String eventType,
                       String envelope, Instant createdAt) {
        this(id, topic, messageKey, eventType, envelope, createdAt, null);
    }

    public OutboxEvent(UUID id, String topic, String messageKey, String eventType,
                       String envelope, Instant createdAt, String traceParent) {
        this.traceParent = traceParent;
        this.id = id;
        this.topic = topic;
        this.messageKey = messageKey;
        this.eventType = eventType;
        this.envelope = envelope;
        this.createdAt = createdAt;
    }

    public void markPublished(Instant when) {
        this.publishedAt = when;
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof OutboxEvent that && Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
