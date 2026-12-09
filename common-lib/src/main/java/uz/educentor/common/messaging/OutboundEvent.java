package uz.educentor.common.messaging;

import java.util.Objects;
import java.util.UUID;

/**
 * What a service wants to publish.
 *
 * @param topic       Kafka topic, see {@link Topics}
 * @param key         partition key: {@code studentId} or {@code aggregateId}, keeps per-key ordering
 * @param eventType   for example {@code user.created}
 * @param version     payload schema version
 * @param aggregateId id of the changed aggregate
 * @param payload     any Jackson-serializable object
 */
public record OutboundEvent(
        String topic,
        String key,
        String eventType,
        int version,
        UUID aggregateId,
        Object payload
) {

    public OutboundEvent {
        Objects.requireNonNull(topic, "topic");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(eventType, "eventType");
        Objects.requireNonNull(aggregateId, "aggregateId");
        Objects.requireNonNull(payload, "payload");
    }
}
