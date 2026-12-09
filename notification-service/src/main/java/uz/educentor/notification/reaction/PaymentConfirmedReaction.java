package uz.educentor.notification.reaction;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import uz.educentor.common.messaging.EventEnvelope;
import uz.educentor.common.messaging.EventEnvelopeReader;
import uz.educentor.notification.config.NotificationProperties;
import uz.educentor.notification.notification.dto.NotificationRequest;
import uz.educentor.notification.notification.entity.NotificationChannel;
import uz.educentor.notification.notification.entity.NotificationType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * A payment was recorded: parents (Telegram, email, app) and the student (app) get a confirmation.
 */
@Component
@RequiredArgsConstructor
public class PaymentConfirmedReaction implements EventReaction {

    private final EventEnvelopeReader reader;
    private final Recipients recipients;
    private final NotificationProperties properties;

    @Override
    public String eventType() {
        return "payment.received";
    }

    @Override
    public List<NotificationRequest> react(EventEnvelope envelope) {
        Payload p = reader.payload(envelope, Payload.class);
        String body = "%s uchun %s so'm to'lov qabul qilindi (%s). Rahmat!".formatted(
                recipients.nameOf(p.studentId()), Texts.money(p.amount()),
                Texts.DATE_TIME.format(p.paidAt().atZone(properties.zone())));
        String title = "To'lov qabul qilindi";
        List<NotificationRequest> requests = new ArrayList<>();
        recipients.parentsOf(p.studentId()).forEach(parent -> requests.add(new NotificationRequest(parent,
                NotificationType.PAYMENT_CONFIRMED, title, body, Set.of(NotificationChannel.TELEGRAM,
                NotificationChannel.EMAIL, NotificationChannel.IN_APP))));
        requests.add(new NotificationRequest(p.studentId(), NotificationType.PAYMENT_CONFIRMED, title, body,
                Set.of(NotificationChannel.IN_APP)));
        return requests;
    }

    record Payload(UUID paymentId, UUID studentId, BigDecimal amount, Instant paidAt) {
    }
}
