package uz.educentor.common.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Sends unpublished outbox rows to Kafka every second and marks them as published.
 * A failed send stops the batch; the row stays unpublished and is retried on the next run.
 */
@Slf4j
@RequiredArgsConstructor
public class OutboxRelay {

    private final OutboxEventRepository repository;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final OutboxProperties properties;
    private final Clock clock;

    @Scheduled(fixedDelayString = "${educentor.outbox.relay-interval:1s}")
    @Transactional
    public void relay() {
        List<OutboxEvent> batch = repository.lockUnpublished(properties.batchSize());
        for (OutboxEvent event : batch) {
            if (!send(event)) {
                return;
            }
            event.markPublished(Instant.now(clock));
        }
    }

    private boolean send(OutboxEvent event) {
        try {
            kafkaTemplate.send(event.getTopic(), event.getMessageKey(), event.getEnvelope())
                    .get(properties.sendTimeout().toMillis(), TimeUnit.MILLISECONDS);
            return true;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return false;
        } catch (ExecutionException | TimeoutException ex) {
            log.warn("Outbox event {} ({}) not sent, will retry: {}",
                    event.getId(), event.getEventType(), ex.getMessage());
            return false;
        }
    }
}
