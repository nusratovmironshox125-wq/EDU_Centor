package uz.educentor.notification.reaction;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import uz.educentor.common.messaging.EventEnvelope;
import uz.educentor.common.messaging.EventEnvelopeReader;
import uz.educentor.notification.config.NotificationProperties;
import uz.educentor.notification.notification.dto.NotificationRequest;
import uz.educentor.notification.notification.entity.NotificationChannel;
import uz.educentor.notification.notification.entity.NotificationType;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A new assignment: every active student of the group is told (in the app and by email).
 */
@Component
@RequiredArgsConstructor
public class NewAssignmentReaction implements EventReaction {

    private final EventEnvelopeReader reader;
    private final Recipients recipients;
    private final NotificationProperties properties;

    @Override
    public String eventType() {
        return "assignment.created";
    }

    @Override
    public List<NotificationRequest> react(EventEnvelope envelope) {
        Payload p = reader.payload(envelope, Payload.class);
        String body = "%s guruhida yangi vazifa: \"%s\". Muddat: %s.".formatted(recipients.groupName(p.groupId()),
                p.title(), Texts.DATE_TIME.format(p.deadline().atZone(properties.zone())));
        return recipients.activeStudentsOf(p.groupId()).stream()
                .map(student -> new NotificationRequest(student, NotificationType.NEW_ASSIGNMENT,
                        "Yangi vazifa: " + p.title(), body,
                        Set.of(NotificationChannel.IN_APP, NotificationChannel.EMAIL)))
                .toList();
    }

    record Payload(UUID assignmentId, UUID groupId, String title, Instant deadline) {
    }
}
