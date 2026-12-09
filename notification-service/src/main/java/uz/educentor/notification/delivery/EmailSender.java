package uz.educentor.notification.delivery;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import uz.educentor.common.replica.UserDirectory;
import uz.educentor.common.replica.UserProfile;
import uz.educentor.notification.config.AsyncConfig;
import uz.educentor.notification.config.NotificationProperties;
import uz.educentor.notification.notification.entity.Notification;
import uz.educentor.notification.notification.entity.NotificationChannel;
import uz.educentor.notification.notification.service.NotificationService;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Plain-text email. In development MailHog catches it ({@code spring.mail.host}); without a mail server the
 * message is only logged (status SKIPPED).
 */
@Slf4j
@Component
public class EmailSender implements NotificationSender {

    private final NotificationService notifications;
    private final UserDirectory users;
    private final ObjectProvider<JavaMailSender> mailSender;
    private final NotificationProperties properties;

    public EmailSender(NotificationService notifications, UserDirectory users,
                       ObjectProvider<JavaMailSender> mailSender, NotificationProperties properties) {
        this.notifications = notifications;
        this.users = users;
        this.mailSender = mailSender;
        this.properties = properties;
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public boolean canReach(UUID userId) {
        return email(userId).isPresent();
    }

    @Override
    @Async(AsyncConfig.EXECUTOR)
    public void deliver(UUID notificationId) {
        Optional<Notification> found = notifications.find(notificationId);
        if (found.isEmpty()) {
            return;
        }
        Notification notification = found.get();
        Optional<String> to = email(notification.getUserId());
        if (to.isEmpty()) {
            notifications.markSkipped(notificationId, "No email address");
            return;
        }
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.info("Email (no mail server configured) to {}: {}", to.get(), notification.getTitle());
            notifications.markSkipped(notificationId, "No mail server, message only logged");
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(properties.email().from());
            message.setTo(to.get());
            message.setSubject(notification.getTitle());
            message.setText(notification.getBody());
            sender.send(message);
            notifications.markSent(notificationId);
        } catch (RuntimeException ex) {
            log.warn("Email {} failed: {}", notificationId, ex.getMessage());
            notifications.markFailed(notificationId, ex.getMessage());
        }
    }

    private Optional<String> email(UUID userId) {
        UserProfile profile = users.findAll(List.of(userId)).get(userId);
        return Optional.ofNullable(profile).map(UserProfile::getEmail).filter(e -> !e.isBlank());
    }
}
