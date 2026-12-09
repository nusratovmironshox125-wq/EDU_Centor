package uz.educentor.notification.reaction;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import uz.educentor.common.messaging.EventEnvelope;
import uz.educentor.common.messaging.EventEnvelopeReader;
import uz.educentor.notification.notification.dto.NotificationRequest;
import uz.educentor.notification.notification.entity.NotificationChannel;
import uz.educentor.notification.notification.entity.NotificationType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Monday summary for parents: attendance, grades and payment of the child in one group.
 */
@Component
@RequiredArgsConstructor
public class WeeklySummaryReaction implements EventReaction {

    private final EventEnvelopeReader reader;
    private final Recipients recipients;

    @Override
    public String eventType() {
        return "weekly-report.ready";
    }

    @Override
    public List<NotificationRequest> react(EventEnvelope envelope) {
        Payload p = reader.payload(envelope, Payload.class);
        String body = """
                %s, %s guruhi (%s haftasi)
                Davomat: %s
                O'rtacha baho: %s
                To'lov: %s
                Qarz: %s so'm""".formatted(recipients.nameOf(p.studentId()),
                p.groupName() == null ? recipients.groupName(p.groupId()) : p.groupName(),
                p.week().format(Texts.DATE), Texts.percent(p.attendancePercent()), Texts.percent(p.averageGrade()),
                Texts.paymentStatus(p.paymentStatus()), Texts.money(p.debt()));
        return recipients.parentsOf(p.studentId()).stream()
                .map(parent -> new NotificationRequest(parent, NotificationType.WEEKLY_SUMMARY, "Haftalik xulosa",
                        body, Set.of(NotificationChannel.TELEGRAM, NotificationChannel.EMAIL,
                        NotificationChannel.IN_APP)))
                .toList();
    }

    record Payload(UUID studentId, UUID groupId, String groupName, LocalDate week, BigDecimal attendancePercent,
                   BigDecimal averageGrade, String paymentStatus, BigDecimal debt) {
    }
}
