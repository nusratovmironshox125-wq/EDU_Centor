package uz.educentor.notification.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import uz.educentor.common.messaging.EventEnvelopeReader;
import uz.educentor.common.messaging.IdempotentConsumer;
import uz.educentor.common.messaging.Topics;

/**
 * Users, groups and enrollments come through the common replica listeners.
 */
@Component
@RequiredArgsConstructor
public class NotificationEventsListener {

    private final EventEnvelopeReader reader;
    private final IdempotentConsumer idempotentConsumer;
    private final NotificationEventRouter router;

    @KafkaListener(topics = {Topics.ATTENDANCE, Topics.LEARNING, Topics.BILLING, Topics.INSIGHT},
            groupId = "${spring.application.name}")
    public void onMessage(String message) {
        idempotentConsumer.process(reader.read(message), router::route);
    }
}
