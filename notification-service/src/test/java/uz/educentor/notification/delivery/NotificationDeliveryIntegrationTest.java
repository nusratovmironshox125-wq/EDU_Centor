package uz.educentor.notification.delivery;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import uz.educentor.common.messaging.EventEnvelope;
import uz.educentor.common.security.Role;
import uz.educentor.notification.notification.entity.Notification;
import uz.educentor.notification.notification.entity.NotificationStatus;
import uz.educentor.notification.notification.entity.NotificationType;
import uz.educentor.notification.support.NotificationIntegrationTest;
import uz.educentor.notification.telegram.client.TelegramClient;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static uz.educentor.notification.notification.entity.NotificationChannel.EMAIL;
import static uz.educentor.notification.notification.entity.NotificationChannel.IN_APP;
import static uz.educentor.notification.notification.entity.NotificationChannel.TELEGRAM;

class NotificationDeliveryIntegrationTest extends NotificationIntegrationTest {

    @MockitoBean
    private TelegramClient telegram;
    @MockitoBean
    private JavaMailSender mail;

    private UUID teacher;
    private UUID student;
    private UUID parent;
    private UUID group;

    @BeforeEach
    void setUp() throws Exception {
        when(telegram.sendMessage(anyLong(), anyString())).thenReturn(true);
        teacher = fx.user(Role.TEACHER, "teacher@example.com");
        student = fx.user(Role.STUDENT, "student@example.com");
        parent = fx.user(Role.PARENT, "parent@example.com");
        fx.link(parent, student);
        group = fx.group(teacher);
        fx.enroll(group, student);
        linkTelegram(parent, Role.PARENT, 2001L);
    }

    @Test
    void absence_notifiesLinkedParentOnTelegramAndInApp() {
        fx.deliver(fx.attendance(group, student, "ABSENT", null));

        List<Notification> sent = awaitDelivered(parent, 2);
        assertThat(sent).allSatisfy(n -> {
            assertThat(n.getType()).isEqualTo(NotificationType.ABSENCE);
            assertThat(n.getStatus()).isEqualTo(NotificationStatus.SENT);
            assertThat(n.getBody()).contains("12.10.2026", "IELTS-1", "darsga kelmadi");
        });
        assertThat(sent).extracting(Notification::getChannel).containsExactlyInAnyOrder(TELEGRAM, IN_APP);
        verify(telegram).sendMessage(eq(2001L), contains("Darsga kelmadi"));
        assertThat(of(student)).isEmpty();
    }

    @Test
    void presentOrRepeatedAbsence_sendsNothing() {
        fx.deliver(fx.attendance(group, student, "PRESENT", null));
        fx.deliver(fx.attendance(group, student, "ABSENT", "ABSENT"));

        assertThat(of(parent)).isEmpty();
    }

    @Test
    void parentWithoutTelegram_getsOnlyInApp() {
        UUID otherParent = fx.user(Role.PARENT);
        fx.link(otherParent, student);

        fx.deliver(fx.attendance(group, student, "ABSENT", "PRESENT"));

        assertThat(awaitDelivered(otherParent, 1)).singleElement()
                .satisfies(n -> assertThat(n.getChannel()).isEqualTo(IN_APP));
    }

    @Test
    void sameEventTwice_notifiesOnce() {
        EventEnvelope event = fx.attendance(group, student, "ABSENT", null);

        assertThat(fx.deliver(event)).isTrue();
        assertThat(fx.deliver(event)).isFalse();

        assertThat(awaitDelivered(parent, 2)).hasSize(2);
        verify(telegram, times(1)).sendMessage(eq(2001L), contains("Darsga kelmadi"));
    }

    @Test
    void riskRed_emailsTeacher_andTellsParents() {
        fx.deliver(fx.riskChanged(group, student, "RED"));

        List<Notification> forTeacher = awaitDelivered(teacher, 2);
        assertThat(forTeacher).extracting(Notification::getChannel).containsExactlyInAnyOrder(IN_APP, EMAIL);
        assertThat(on(forTeacher, EMAIL).getStatus()).isEqualTo(NotificationStatus.SENT);
        ArgumentCaptor<SimpleMailMessage> message = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mail).send(message.capture());
        assertThat(message.getValue().getTo()).containsExactly("teacher@example.com");
        assertThat(message.getValue().getText()).contains("qizil", "75", "ketma-ket");

        assertThat(awaitDelivered(parent, 2)).extracting(Notification::getChannel)
                .containsExactlyInAnyOrder(TELEGRAM, IN_APP);
    }

    @Test
    void riskYellow_sendsNothing() {
        fx.deliver(fx.riskChanged(group, student, "YELLOW"));

        assertThat(of(teacher)).isEmpty();
        assertThat(of(parent)).isEmpty();
    }

    @Test
    void paymentReceived_confirmsToParentOnAllChannels_andStudentInApp() {
        fx.deliver(fx.paymentReceived(student, "500000.00"));

        List<Notification> forParent = awaitDelivered(parent, 3);
        assertThat(forParent).extracting(Notification::getChannel)
                .containsExactlyInAnyOrder(TELEGRAM, EMAIL, IN_APP);
        assertThat(forParent).allSatisfy(n -> assertThat(n.getBody()).contains("500 000"));
        assertThat(awaitDelivered(student, 1)).singleElement()
                .satisfies(n -> assertThat(n.getType()).isEqualTo(NotificationType.PAYMENT_CONFIRMED));
    }

    @Test
    void debtBecomesOverdue_remindsOnce() {
        fx.deliver(fx.paymentStatus(group, student, "OVERDUE", "PENDING"));
        fx.deliver(fx.paymentStatus(group, student, "OVERDUE", "OVERDUE"));

        assertThat(awaitDelivered(parent, 3)).allSatisfy(n ->
                assertThat(n.getType()).isEqualTo(NotificationType.DEBT_REMINDER));
    }

    @Test
    void newAssignment_tellsActiveStudents() {
        fx.deliver(fx.assignmentCreated(group));

        assertThat(awaitDelivered(student, 2)).extracting(Notification::getChannel)
                .containsExactlyInAnyOrder(IN_APP, EMAIL);
    }

    @Test
    void weeklyReport_summarisesForParents() {
        fx.deliver(fx.envelope("weekly-report.ready", student, java.util.Map.of("studentId", student,
                "groupId", group, "groupName", "IELTS-1", "week", "2026-10-12", "attendancePercent", 87.5,
                "averageGrade", 72.0, "paymentStatus", "PAID", "debt", 0, "riskLevel", "GREEN", "riskScore", 10)));

        List<Notification> forParent = awaitDelivered(parent, 3);
        assertThat(forParent).allSatisfy(n -> {
            assertThat(n.getType()).isEqualTo(NotificationType.WEEKLY_SUMMARY);
            assertThat(n.getBody()).contains("87.5%", "to'langan");
        });
    }

    @Test
    void telegramFailure_isRecordedAsFailed_andOtherChannelsStillSent() {
        doThrow(new IllegalStateException("Bad Gateway")).when(telegram).sendMessage(eq(2001L), anyString());
        doThrow(new org.springframework.mail.MailSendException("SMTP down")).when(mail)
                .send(any(SimpleMailMessage.class));

        fx.deliver(fx.paymentReceived(student, "100000"));

        List<Notification> forParent = awaitDelivered(parent, 3);
        assertThat(on(forParent, TELEGRAM).getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(on(forParent, TELEGRAM).getError()).contains("Bad Gateway");
        assertThat(on(forParent, EMAIL).getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(on(forParent, IN_APP).getStatus()).isEqualTo(NotificationStatus.SENT);
    }
}
