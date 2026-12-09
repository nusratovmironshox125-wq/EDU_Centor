package uz.educentor.common.messaging;

import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OutboxRelayTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");
    private static final int BATCH = 100;

    private final OutboxEventRepository repository = mock(OutboxEventRepository.class);
    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
    private final OutboxRelay relay = new OutboxRelay(repository, kafka,
            new OutboxProperties(BATCH, Duration.ofSeconds(1)), Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void relay_successfulSend_marksEventsPublished() {
        OutboxEvent first = event("k1");
        OutboxEvent second = event("k2");
        when(repository.lockUnpublished(BATCH)).thenReturn(List.of(first, second));
        when(kafka.send(eq(Topics.USER), anyString(), anyString())).thenReturn(succeeded());

        relay.relay();

        assertThat(first.getPublishedAt()).isEqualTo(NOW);
        assertThat(second.getPublishedAt()).isEqualTo(NOW);
    }

    @Test
    void relay_failedSend_stopsBatchAndLeavesEventsUnpublished() {
        OutboxEvent first = event("k1");
        OutboxEvent second = event("k2");
        when(repository.lockUnpublished(BATCH)).thenReturn(List.of(first, second));
        when(kafka.send(Topics.USER, "k1", "{}"))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker down")));

        relay.relay();

        assertThat(first.getPublishedAt()).isNull();
        assertThat(second.getPublishedAt()).isNull();
        verify(kafka, never()).send(Topics.USER, "k2", "{}");
    }

    private static OutboxEvent event(String key) {
        return new OutboxEvent(UUID.randomUUID(), Topics.USER, key, "user.created", "{}", NOW);
    }

    private static CompletableFuture<SendResult<String, String>> succeeded() {
        return CompletableFuture.completedFuture(null);
    }
}
