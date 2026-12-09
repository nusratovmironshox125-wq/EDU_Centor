package uz.educentor.notification.messaging;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import uz.educentor.common.messaging.InternalEvents;
import uz.educentor.common.messaging.InternalEventsToken;
import uz.educentor.common.messaging.Topics;
import uz.educentor.common.security.Role;
import uz.educentor.notification.notification.entity.NotificationChannel;
import uz.educentor.notification.support.NotificationIntegrationTest;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Through the internal event endpoint, as the other services' outbox relays call it: an event on
 * {@code edu.attendance} becomes a notification once, a message that can not be read is rejected with 400 (the
 * sender marks it FAILED) without blocking the next ones, and a call without the internal token is refused.
 */
class NotificationEventDeliveryIntegrationTest extends NotificationIntegrationTest {

    private static final String POISON = "this is not an event envelope";

    @Autowired
    private InternalEventsToken eventsToken;

    @Test
    void poisonMessage_isRejected_andNextEventIsStillHandledOnce() throws Exception {
        UUID student = fx.user(Role.STUDENT);
        UUID parent = fx.user(Role.PARENT);
        fx.link(parent, student);
        UUID group = fx.group(fx.user(Role.TEACHER));

        deliver(Topics.ATTENDANCE, POISON, eventsToken.value()).andExpect(status().isBadRequest());
        String event = objectMapper.writeValueAsString(fx.attendance(group, student, "ABSENT", null));
        deliver(Topics.ATTENDANCE, event, eventsToken.value()).andExpect(status().isNoContent());
        // at-least-once: the relay may send the same event again
        deliver(Topics.ATTENDANCE, event, eventsToken.value()).andExpect(status().isNoContent());

        assertThat(awaitDelivered(parent, 1, Duration.ofSeconds(20))).singleElement()
                .satisfies(n -> assertThat(n.getChannel()).isEqualTo(NotificationChannel.IN_APP));
    }

    @Test
    void withoutInternalToken_isRefused() throws Exception {
        UUID student = fx.user(Role.STUDENT);
        UUID group = fx.group(fx.user(Role.TEACHER));
        String event = objectMapper.writeValueAsString(fx.attendance(group, student, "ABSENT", null));

        deliver(Topics.ATTENDANCE, event, "wrong").andExpect(status().isUnauthorized());
    }

    @Test
    void topicThisServiceDoesNotReceive_isUnprocessable() throws Exception {
        deliver(Topics.VIDEO, "{}", eventsToken.value()).andExpect(status().isUnprocessableEntity());
    }

    private ResultActions deliver(String topic, String body, String token) throws Exception {
        return mockMvc.perform(post(InternalEvents.PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .header(InternalEvents.TOPIC_HEADER, topic)
                .header(InternalEvents.TOKEN_HEADER, token)
                .content(body));
    }
}
