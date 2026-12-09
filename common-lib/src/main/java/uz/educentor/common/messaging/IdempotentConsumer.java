package uz.educentor.common.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.function.Consumer;

/**
 * Runs a handler at most once per {@code eventId}. The handler and the {@code processed_events} insert share
 * one transaction, so a duplicate delivery after a crash is skipped and a failed handler leaves no mark.
 */
@Slf4j
@RequiredArgsConstructor
public class IdempotentConsumer {

    private final ProcessedEventRepository repository;
    private final Clock clock;

    /**
     * @return {@code true} if the handler ran, {@code false} if the event was a duplicate
     */
    @Transactional
    public boolean process(EventEnvelope envelope, Consumer<EventEnvelope> handler) {
        if (repository.existsById(envelope.eventId())) {
            log.debug("Skipping duplicate event {} ({})", envelope.eventId(), envelope.eventType());
            return false;
        }
        handler.accept(envelope);
        repository.save(new ProcessedEvent(envelope.eventId(), envelope.eventType(), Instant.now(clock)));
        return true;
    }
}
