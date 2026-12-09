package uz.educentor.common.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.common.tracing.TraceParentSource;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/**
 * Stores the event in {@code outbox_events}, and one {@code outbox_deliveries} row for every service that receives
 * its topic ({@link EventRoutes}), inside the caller's transaction. {@link OutboxRelay} delivers it afterwards, so
 * a committed business change never loses its event.
 */
@RequiredArgsConstructor
public class OutboxEventPublisher implements EventPublisher {

    private final OutboxEventRepository events;
    private final OutboxDeliveryRepository deliveries;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final String producer;
    private final TraceParentSource traceParents;

    public OutboxEventPublisher(OutboxEventRepository events, OutboxDeliveryRepository deliveries,
                                ObjectMapper objectMapper, Clock clock, String producer) {
        this(events, deliveries, objectMapper, clock, producer, TraceParentSource.none());
    }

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
        OutboxEvent stored = events.save(new OutboxEvent(
                eventId, event.topic(), event.key(), event.eventType(), serialize(envelope), now,
                traceParents.current().orElse(null)));
        for (String target : EventRoutes.subscribers(event.topic())) {
            deliveries.save(new OutboxDelivery(stored, target, now));
        }
    }

    private String serialize(EventEnvelope envelope) {
        try {
            return objectMapper.writeValueAsString(envelope);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Cannot serialize event " + envelope.eventType(), ex);
        }
    }
}
