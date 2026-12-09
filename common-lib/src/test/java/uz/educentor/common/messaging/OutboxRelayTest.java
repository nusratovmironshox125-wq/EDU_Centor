package uz.educentor.common.messaging;

import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.Header;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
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
        when(kafka.send(any(ProducerRecord.class))).thenReturn(succeeded());

        relay.relay();

        assertThat(first.getPublishedAt()).isEqualTo(NOW);
        assertThat(second.getPublishedAt()).isEqualTo(NOW);
    }

    @Test
    @SuppressWarnings("unchecked")
    void relay_storedTraceParent_isSentAsKafkaHeader() {
        String traceParent = "00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01";
        OutboxEvent traced = new OutboxEvent(UUID.randomUUID(), Topics.USER, "k1", "user.created", "{}", NOW,
                traceParent);
        OutboxEvent untraced = event("k2");
        when(repository.lockUnpublished(BATCH)).thenReturn(List.of(traced, untraced));
        when(kafka.send(any(ProducerRecord.class))).thenReturn(succeeded());

        relay.relay();

        ArgumentCaptor<ProducerRecord<String, String>> sent = ArgumentCaptor.forClass(ProducerRecord.class);
        verify(kafka, times(2)).send(sent.capture());
        Header header = sent.getAllValues().getFirst().headers().lastHeader("traceparent");
        assertThat(new String(header.value(), StandardCharsets.UTF_8)).isEqualTo(traceParent);
        assertThat(sent.getAllValues().getFirst().key()).isEqualTo("k1");
        assertThat(sent.getAllValues().get(1).headers().lastHeader("traceparent")).isNull();
    }

    @Test
    void relay_failedSend_stopsBatchAndLeavesEventsUnpublished() {
        OutboxEvent first = event("k1");
        OutboxEvent second = event("k2");
        when(repository.lockUnpublished(BATCH)).thenReturn(List.of(first, second));
        when(kafka.send(any(ProducerRecord.class)))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("broker down")));

        relay.relay();

        assertThat(first.getPublishedAt()).isNull();
        assertThat(second.getPublishedAt()).isNull();
        verify(kafka, times(1)).send(any(ProducerRecord.class));
    }

    private static OutboxEvent event(String key) {
        return new OutboxEvent(UUID.randomUUID(), Topics.USER, key, "user.created", "{}", NOW);
    }

    private static CompletableFuture<SendResult<String, String>> succeeded() {
        return CompletableFuture.completedFuture(null);
    }
}
