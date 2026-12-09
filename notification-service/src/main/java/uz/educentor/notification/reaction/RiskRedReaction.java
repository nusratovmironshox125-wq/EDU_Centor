package uz.educentor.notification.reaction;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import uz.educentor.common.messaging.EventEnvelope;
import uz.educentor.common.messaging.EventEnvelopeReader;
import uz.educentor.notification.notification.dto.NotificationRequest;
import uz.educentor.notification.notification.entity.NotificationChannel;
import uz.educentor.notification.notification.entity.NotificationType;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * A student moved to RED on the risk radar: the teacher (app, email) and the parents (Telegram, app) are told.
 * insight-service sends the event only when the level changes, so this happens once.
 */
@Component
@RequiredArgsConstructor
public class RiskRedReaction implements EventReaction {

    private static final String RED = "RED";

    private final EventEnvelopeReader reader;
    private final Recipients recipients;

    @Override
    public String eventType() {
        return "risk.level-changed";
    }

    @Override
    public List<NotificationRequest> react(EventEnvelope envelope) {
        Payload p = reader.payload(envelope, Payload.class);
        if (!RED.equals(p.level())) {
            return List.of();
        }
        String reasons = p.reasons() == null ? "" : p.reasons().stream().map(r -> Texts.riskReason(r.code()))
                .collect(Collectors.joining(", "));
        String body = "%s (%s guruhi) xavf radarida qizil darajada: %d ball. Sabablar: %s.".formatted(
                recipients.nameOf(p.studentId()), p.groupName() == null ? recipients.groupName(p.groupId())
                        : p.groupName(), p.score(), reasons);
        String title = "Xavf radari: qizil daraja";
        List<NotificationRequest> requests = new ArrayList<>();
        UUID teacher = p.teacherId() != null ? p.teacherId() : recipients.teacherOf(p.groupId()).orElse(null);
        if (teacher != null) {
            requests.add(new NotificationRequest(teacher, NotificationType.RISK_RED, title, body,
                    Set.of(NotificationChannel.IN_APP, NotificationChannel.EMAIL)));
        }
        recipients.parentsOf(p.studentId()).forEach(parent -> requests.add(new NotificationRequest(parent,
                NotificationType.RISK_RED, title, body,
                Set.of(NotificationChannel.TELEGRAM, NotificationChannel.IN_APP))));
        return requests;
    }

    record Payload(UUID studentId, UUID groupId, String groupName, UUID teacherId, String level, int score,
                   List<Reason> reasons) {
    }

    record Reason(String code, int points, String detail) {
    }
}
