package uz.educentor.common.groupreplica;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import uz.educentor.common.messaging.EventEnvelopeReader;
import uz.educentor.common.messaging.IdempotentConsumer;
import uz.educentor.common.messaging.Topics;

/**
 * Keeps the group replica up to date. Each service consumes with its own group id.
 */
@RequiredArgsConstructor
public class GroupEventsListener {

    private final EventEnvelopeReader reader;
    private final IdempotentConsumer idempotentConsumer;
    private final GroupReplicaService replica;

    @KafkaListener(topics = {Topics.GROUP, Topics.ENROLLMENT}, groupId = "${spring.application.name}")
    public void onMessage(String message) {
        idempotentConsumer.process(reader.read(message), replica::apply);
    }
}
