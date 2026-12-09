package uz.educentor.insight.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import uz.educentor.common.messaging.EventEnvelopeReader;
import uz.educentor.common.messaging.IdempotentConsumer;
import uz.educentor.common.messaging.Topics;

/**
 * Consumes the topics insight-service builds its aggregates from. Users, groups and enrollments come through
 * the common replica listeners.
 */
@Component
@RequiredArgsConstructor
public class InsightEventsListener {

    private final EventEnvelopeReader reader;
    private final IdempotentConsumer idempotentConsumer;
    private final InsightEventHandler handler;

    @KafkaListener(topics = {Topics.ATTENDANCE, Topics.LEARNING, Topics.BILLING, Topics.VIDEO},
            groupId = "${spring.application.name}")
    public void onMessage(String message) {
        idempotentConsumer.process(reader.read(message), handler::handle);
    }
}
