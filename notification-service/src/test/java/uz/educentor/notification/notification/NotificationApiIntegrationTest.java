package uz.educentor.notification.notification;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import uz.educentor.common.security.Role;
import uz.educentor.notification.support.NotificationIntegrationTest;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class NotificationApiIntegrationTest extends NotificationIntegrationTest {

    @Test
    void ownInAppNotifications_listedNewestFirst_unreadCountAndMarkRead() throws Exception {
        UUID student = fx.user(Role.STUDENT);
        fx.deliver(fx.paymentReceived(student, "100000"));
        clock.set(NOW.plusSeconds(60));
        fx.deliver(fx.paymentReceived(student, "200000"));
        awaitDelivered(student, 2);
        String bearer = fx.bearer(student, Role.STUDENT);

        JsonNode page = data(mockMvc.perform(get("/api/v1/notifications").header("Authorization", bearer))
                .andExpect(status().isOk()).andReturn());
        assertThat(page.get("totalElements").asLong()).isEqualTo(2);
        UUID id = UUID.fromString(page.get("content").get(0).get("id").asText());

        mockMvc.perform(get("/api/v1/notifications/unread-count").header("Authorization", bearer))
                .andExpect(jsonPath("$.data.unread").value(2));
        mockMvc.perform(patch("/api/v1/notifications/{id}/read", id).header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.readAt").value("2026-10-12T05:01:00Z"));
        mockMvc.perform(get("/api/v1/notifications/unread-count").header("Authorization", bearer))
                .andExpect(jsonPath("$.data.unread").value(1));
        mockMvc.perform(get("/api/v1/notifications").param("unread", "true").header("Authorization", bearer))
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void someoneElsesNotification_looksMissing() throws Exception {
        UUID student = fx.user(Role.STUDENT);
        fx.deliver(fx.paymentReceived(student, "100000"));
        UUID id = awaitDelivered(student, 1).getFirst().getId();
        UUID stranger = fx.user(Role.STUDENT);

        mockMvc.perform(patch("/api/v1/notifications/{id}/read", id)
                        .header("Authorization", fx.bearer(stranger, Role.STUDENT)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/notifications").header("Authorization", fx.bearer(stranger, Role.STUDENT)))
                .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    void withoutToken_isUnauthorized() throws Exception {
        mockMvc.perform(get("/api/v1/notifications")).andExpect(status().isUnauthorized());
    }
}
