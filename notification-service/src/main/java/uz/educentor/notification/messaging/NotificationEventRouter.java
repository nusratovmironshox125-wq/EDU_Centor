package uz.educentor.notification.messaging;

import org.springframework.stereotype.Component;
import uz.educentor.common.messaging.EventEnvelope;
import uz.educentor.notification.delivery.NotificationPlanner;
import uz.educentor.notification.notification.dto.NotificationRequest;
import uz.educentor.notification.reaction.EventReaction;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Finds the reactions of an event type among every {@link EventReaction} bean and stores their notifications.
 * Runs inside the {@code IdempotentConsumer} transaction, so an event that arrives twice notifies once.
 */
@Component
public class NotificationEventRouter {

    private final Map<String, List<EventReaction>> reactions;
    private final NotificationPlanner planner;

    public NotificationEventRouter(List<EventReaction> all, NotificationPlanner planner) {
        this.reactions = all.stream().collect(Collectors.groupingBy(EventReaction::eventType));
        this.planner = planner;
    }

    public void route(EventEnvelope envelope) {
        List<NotificationRequest> requests = reactions.getOrDefault(envelope.eventType(), List.of()).stream()
                .flatMap(reaction -> reaction.react(envelope).stream())
                .toList();
        if (!requests.isEmpty()) {
            planner.plan(requests);
        }
    }
}
