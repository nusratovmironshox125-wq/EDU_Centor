package uz.educentor.common.replica;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import uz.educentor.common.messaging.EventEnvelopeReader;
import uz.educentor.common.messaging.IdempotentConsumer;
import uz.educentor.common.messaging.Topics;

/**
 * Keeps the user replica up to date. Each service consumes with its own group id.
 */
@RequiredArgsConstructor
public class UserEventsListener {

    private final EventEnvelopeReader reader;
    private final IdempotentConsumer idempotentConsumer;
    private final UserReplicaService replica;

    @KafkaListener(topics = Topics.USER, groupId = "${spring.application.name}")
    public void onMessage(String message) {
        idempotentConsumer.process(reader.read(message), replica::apply);
    }
}
