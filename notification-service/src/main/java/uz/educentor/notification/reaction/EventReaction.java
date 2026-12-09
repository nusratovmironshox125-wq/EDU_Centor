package uz.educentor.notification.reaction;

import uz.educentor.common.messaging.EventEnvelope;
import uz.educentor.notification.notification.dto.NotificationRequest;

import java.util.List;

/**
 * Turns one event type into notifications. A new reaction is a new implementation (OCP).
 */
public interface EventReaction {

    String eventType();

    /** Empty when the event needs no message (for example an absence corrected to present). */
    List<NotificationRequest> react(EventEnvelope envelope);
}
