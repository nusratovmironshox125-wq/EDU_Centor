package uz.educentor.common.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/**
 * Stores the event in {@code outbox_events} inside the caller's transaction.
 * {@link OutboxRelay} sends it to Kafka afterwards, so a committed business change never loses its event.
 */
@RequiredArgsConstructor
public class OutboxEventPublisher implements EventPublisher {

    private final OutboxEventRepository repository;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final String producer;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void publish(OutboundEvent event) {
        UUID eventId = UUID.randomUUID();
        Instant now = Instant.now(clock);
        EventEnvelope envelope = new EventEnvelope(
                eventId,
                event.eventType(),
                event.version(),
                now,
                producer,
                event.aggregateId(),
                objectMapper.valueToTree(event.payload()));
        repository.save(new OutboxEvent(
                eventId, event.topic(), event.key(), event.eventType(), serialize(envelope), now));
    }

    private String serialize(EventEnvelope envelope) {
        try {
            return objectMapper.writeValueAsString(envelope);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Cannot serialize event " + envelope.eventType(), ex);
        }
    }
}
