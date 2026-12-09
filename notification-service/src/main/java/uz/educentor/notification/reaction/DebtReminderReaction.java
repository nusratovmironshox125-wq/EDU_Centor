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
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A charge became overdue: parents (Telegram, email, app) and the student (app) get a reminder once.
 */
@Component
@RequiredArgsConstructor
public class DebtReminderReaction implements EventReaction {

    private static final String OVERDUE = "OVERDUE";

    private final EventEnvelopeReader reader;
    private final Recipients recipients;

    @Override
    public String eventType() {
        return "payment-status.changed";
    }

    @Override
    public List<NotificationRequest> react(EventEnvelope envelope) {
        Payload p = reader.payload(envelope, Payload.class);
        if (!OVERDUE.equals(p.status()) || OVERDUE.equals(p.previousStatus())) {
            return List.of();
        }
        String body = "%s: %s guruhi, %s oyi uchun %s so'm to'lanmagan. To'lov muddati %s edi.".formatted(
                recipients.nameOf(p.studentId()), recipients.groupName(p.groupId()), p.period(),
                Texts.money(p.debt()), p.dueDate().format(Texts.DATE));
        String title = "To'lov eslatmasi";
        List<NotificationRequest> requests = new ArrayList<>();
        recipients.parentsOf(p.studentId()).forEach(parent -> requests.add(new NotificationRequest(parent,
                NotificationType.DEBT_REMINDER, title, body, Set.of(NotificationChannel.TELEGRAM,
                NotificationChannel.EMAIL, NotificationChannel.IN_APP))));
        requests.add(new NotificationRequest(p.studentId(), NotificationType.DEBT_REMINDER, title, body,
                Set.of(NotificationChannel.IN_APP)));
        return requests;
    }

    record Payload(UUID studentId, UUID groupId, String period, String status, String previousStatus,
                   BigDecimal debt, LocalDate dueDate) {
    }
}
