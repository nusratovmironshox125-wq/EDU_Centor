package uz.educentor.common.messaging;

import java.util.Objects;
import java.util.UUID;

/**
 * What a service wants to publish.
 *
 * @param topic       see {@link Topics}; {@link EventRoutes} decides which services receive it
 * @param key         {@code studentId} or {@code aggregateId}; stored for searching the outbox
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
