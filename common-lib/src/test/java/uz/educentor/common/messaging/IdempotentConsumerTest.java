package uz.educentor.common.messaging;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IdempotentConsumerTest {

    private final ProcessedEventRepository repository = mock(ProcessedEventRepository.class);
    private final IdempotentConsumer consumer = new IdempotentConsumer(repository, Clock.systemUTC());
    private final EventEnvelope envelope = new EventEnvelope(UUID.randomUUID(), "user.created", 1,
            Instant.now(), "auth-service", UUID.randomUUID(), null);

    @Test
    void process_newEvent_runsHandlerAndRecordsIt() {
        when(repository.existsById(envelope.eventId())).thenReturn(false);
        var calls = new AtomicInteger();

        boolean processed = consumer.process(envelope, e -> calls.incrementAndGet());

        assertThat(processed).isTrue();
        assertThat(calls).hasValue(1);
        verify(repository).save(any(ProcessedEvent.class));
    }

    @Test
    void process_duplicateEvent_skipsHandler() {
        when(repository.existsById(envelope.eventId())).thenReturn(true);
        var calls = new AtomicInteger();

        boolean processed = consumer.process(envelope, e -> calls.incrementAndGet());

        assertThat(processed).isFalse();
        assertThat(calls).hasValue(0);
        verify(repository, never()).save(any());
    }
}
