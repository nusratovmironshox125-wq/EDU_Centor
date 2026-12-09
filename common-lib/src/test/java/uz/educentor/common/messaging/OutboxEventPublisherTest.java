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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class OutboxEventPublisherTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");

    private final OutboxEventRepository repository = mock(OutboxEventRepository.class);
    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private final OutboxEventPublisher publisher = new OutboxEventPublisher(
            repository, objectMapper, Clock.fixed(NOW, ZoneOffset.UTC), "auth-service");

    @Test
    void publish_event_storesEnvelopeInOutbox() throws Exception {
        UUID userId = UUID.randomUUID();
        var event = new OutboundEvent(Topics.USER, userId.toString(), "user.created", 1, userId,
                Map.of("fullName", "Ali Valiyev"));

        publisher.publish(event);

        var captor = ArgumentCaptor.forClass(OutboxEvent.class);
        verify(repository).save(captor.capture());
        OutboxEvent saved = captor.getValue();
        assertThat(saved.getTopic()).isEqualTo(Topics.USER);
        assertThat(saved.getMessageKey()).isEqualTo(userId.toString());
        assertThat(saved.getPublishedAt()).isNull();

        JsonNode envelope = objectMapper.readTree(saved.getEnvelope());
        assertThat(envelope.get("eventId").asText()).isEqualTo(saved.getId().toString());
        assertThat(envelope.get("eventType").asText()).isEqualTo("user.created");
        assertThat(envelope.get("version").asInt()).isEqualTo(1);
        assertThat(envelope.get("producer").asText()).isEqualTo("auth-service");
        assertThat(envelope.get("aggregateId").asText()).isEqualTo(userId.toString());
        assertThat(envelope.get("payload").get("fullName").asText()).isEqualTo("Ali Valiyev");
    }
}
