package uz.educentor.notification.delivery;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import uz.educentor.common.security.Role;
import uz.educentor.notification.notification.entity.Notification;
import uz.educentor.notification.notification.entity.NotificationStatus;
import uz.educentor.notification.support.NotificationIntegrationTest;
import uz.educentor.notification.telegram.client.LoggingTelegramClient;
import uz.educentor.notification.telegram.client.TelegramClient;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static uz.educentor.notification.notification.entity.NotificationChannel.EMAIL;
import static uz.educentor.notification.notification.entity.NotificationChannel.IN_APP;
import static uz.educentor.notification.notification.entity.NotificationChannel.TELEGRAM;

/**
 * No bot token and no mail server (the default without .env): the service still runs, messages are only logged.
 */
class NoTelegramTokenIntegrationTest extends NotificationIntegrationTest {

    @Autowired
    private TelegramClient telegram;

    @Test
    void withoutTokenOrMailServer_messagesAreLoggedAndSkipped_inAppStillSent() throws Exception {
        assertThat(telegram).isInstanceOf(LoggingTelegramClient.class);
        UUID student = fx.user(Role.STUDENT);
        UUID parent = fx.user(Role.PARENT, "parent@example.com");
        fx.link(parent, student);
        linkTelegram(parent, Role.PARENT, 3001L);

        fx.deliver(fx.paymentReceived(student, "250000"));

        List<Notification> sent = awaitDelivered(parent, 3);
        assertThat(on(sent, TELEGRAM).getStatus()).isEqualTo(NotificationStatus.SKIPPED);
        assertThat(on(sent, EMAIL).getStatus()).isEqualTo(NotificationStatus.SKIPPED);
        assertThat(on(sent, IN_APP).getStatus()).isEqualTo(NotificationStatus.SENT);
    }
}
