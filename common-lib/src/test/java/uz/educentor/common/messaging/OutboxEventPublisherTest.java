package uz.educentor.common.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OutboxEventPublisherTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");

    private final OutboxEventRepository events = mock(OutboxEventRepository.class);
    private final OutboxDeliveryRepository deliveries = mock(OutboxDeliveryRepository.class);
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private final OutboxEventPublisher publisher = new OutboxEventPublisher(
            events, deliveries, objectMapper, Clock.fixed(NOW, ZoneOffset.UTC), "auth-service");

    @Test
    void publish_event_storesEnvelopeInOutbox() throws Exception {
        when(events.save(any(OutboxEvent.class))).thenAnswer(call -> call.getArgument(0));
        UUID userId = UUID.randomUUID();
        var event = new OutboundEvent(Topics.USER, userId.toString(), "user.created", 1, userId,
                Map.of("fullName", "Ali Valiyev"));

        publisher.publish(event);

        var captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(events).save(captor.capture());
        OutboxEvent saved = captor.getValue();
        assertThat(saved.getTopic()).isEqualTo(Topics.USER);
        assertThat(saved.getMessageKey()).isEqualTo(userId.toString());

        JsonNode envelope = objectMapper.readTree(saved.getEnvelope());
        assertThat(envelope.get("eventId").asText()).isEqualTo(saved.getId().toString());
        assertThat(envelope.get("eventType").asText()).isEqualTo("user.created");
        assertThat(envelope.get("version").asInt()).isEqualTo(1);
        assertThat(envelope.get("producer").asText()).isEqualTo("auth-service");
        assertThat(envelope.get("aggregateId").asText()).isEqualTo(userId.toString());
        assertThat(envelope.get("payload").get("fullName").asText()).isEqualTo("Ali Valiyev");
    }

    @Test
    void publish_event_queuesOnePendingDeliveryPerSubscriber() {
        when(events.save(any(OutboxEvent.class))).thenAnswer(call -> call.getArgument(0));
        UUID studentId = UUID.randomUUID();

        publisher.publish(new OutboundEvent(Topics.ATTENDANCE, studentId.toString(), "attendance.marked", 1,
                UUID.randomUUID(), Map.of("studentId", studentId)));

        var captor = ArgumentCaptor.forClass(OutboxDelivery.class);
        verify(deliveries, times(2)).save(captor.capture());
        assertThat(captor.getAllValues())
                .extracting(OutboxDelivery::getTargetService)
                .containsExactly(EventRoutes.INSIGHT, EventRoutes.NOTIFICATION);
        assertThat(captor.getAllValues()).allSatisfy(delivery -> {
            assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.PENDING);
            assertThat(delivery.getNextAttemptAt()).isEqualTo(NOW);
            assertThat(delivery.getAttempts()).isZero();
        });
    }

    @Test
    void publish_topicWithoutSubscribers_storesOnlyTheEvent() {
        when(events.save(any(OutboxEvent.class))).thenAnswer(call -> call.getArgument(0));
        UUID id = UUID.randomUUID();

        publisher.publish(new OutboundEvent("edu.nobody", id.toString(), "nothing.happened", 1, id, Map.of()));

        verify(events).save(any(OutboxEvent.class));
        verify(deliveries, never()).save(any(OutboxDelivery.class));
    }
}
