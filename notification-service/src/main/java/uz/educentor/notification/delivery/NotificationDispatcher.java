package uz.educentor.notification.delivery;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import uz.educentor.notification.notification.service.NotificationService;
import uz.educentor.notification.notification.service.NotificationsCreated;

/**
 * Hands committed notifications to their senders (which run asynchronously).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationDispatcher {

    private final NotificationService notifications;
    private final SenderRegistry senders;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onCreated(NotificationsCreated created) {
        created.ids().forEach(id -> notifications.find(id).ifPresent(notification ->
                senders.forChannel(notification.getChannel()).ifPresentOrElse(
                        sender -> sender.deliver(id),
                        () -> notifications.markSkipped(id, "No sender for " + notification.getChannel()))));
    }
}
