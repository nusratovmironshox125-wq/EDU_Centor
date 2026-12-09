package uz.educentor.common.messaging;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.UUID;

/**
 * Wire format of every event (the body of {@code POST /internal/events}). Payload fields per event type are documented in {@code docs/events.md}.
 */
public record EventEnvelope(
        UUID eventId,
        String eventType,
        int version,
        Instant occurredAt,
        String producer,
        UUID aggregateId,
        JsonNode payload
) {
}
