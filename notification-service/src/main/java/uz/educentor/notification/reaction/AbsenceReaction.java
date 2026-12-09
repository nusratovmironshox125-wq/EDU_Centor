package uz.educentor.notification.reaction;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import uz.educentor.common.messaging.EventEnvelope;
import uz.educentor.common.messaging.EventEnvelopeReader;
import uz.educentor.notification.notification.dto.NotificationRequest;
import uz.educentor.notification.notification.entity.NotificationChannel;
import uz.educentor.notification.notification.entity.NotificationType;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The student missed a lesson: parents are told (Telegram and in the app). A mark corrected to ABSENT again
 * does not repeat the message.
 */
@Component
@RequiredArgsConstructor
public class AbsenceReaction implements EventReaction {

    private static final String ABSENT = "ABSENT";

    private final EventEnvelopeReader reader;
    private final Recipients recipients;

    @Override
    public String eventType() {
        return "attendance.marked";
    }

    @Override
    public List<NotificationRequest> react(EventEnvelope envelope) {
        Payload p = reader.payload(envelope, Payload.class);
        if (!ABSENT.equals(p.status()) || ABSENT.equals(p.previousStatus())) {
            return List.of();
        }
        String student = recipients.nameOf(p.studentId());
        String body = "%s %s kuni %s guruhidagi darsga kelmadi.".formatted(student,
                p.lessonDate().format(Texts.DATE), recipients.groupName(p.groupId()));
        return recipients.parentsOf(p.studentId()).stream()
                .map(parent -> new NotificationRequest(parent, NotificationType.ABSENCE, "Darsga kelmadi", body,
                        Set.of(NotificationChannel.TELEGRAM, NotificationChannel.IN_APP)))
                .toList();
    }

    record Payload(UUID studentId, UUID groupId, LocalDate lessonDate, String status, String previousStatus) {
    }
}
