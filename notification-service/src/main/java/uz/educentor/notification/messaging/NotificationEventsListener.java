package uz.educentor.notification.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import uz.educentor.common.messaging.EventEnvelope;
import uz.educentor.common.messaging.EventSubscriber;
import uz.educentor.common.messaging.Topics;

import java.util.Set;

/**
 * Users, groups and enrollments come through the common replica subscribers.
 */
@Component
@RequiredArgsConstructor
public class NotificationEventsListener implements EventSubscriber {

    private final NotificationEventRouter router;

    @Override
    public Set<String> topics() {
        return Set.of(Topics.ATTENDANCE, Topics.LEARNING, Topics.BILLING, Topics.INSIGHT);
    }

    @Override
    public void handle(EventEnvelope envelope) {
        router.route(envelope);
    }
}
