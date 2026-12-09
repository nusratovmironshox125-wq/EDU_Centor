package uz.educentor.notification.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import uz.educentor.common.groupreplica.GroupReplicaService;
import uz.educentor.common.messaging.IdempotentConsumer;
import uz.educentor.common.replica.UserReplicaService;
import uz.educentor.common.security.JwtTokenService;
import uz.educentor.common.security.Role;
import uz.educentor.common.test.ServiceIntegrationTest;
import uz.educentor.notification.messaging.NotificationEventRouter;
import uz.educentor.notification.notification.entity.Notification;
import uz.educentor.notification.notification.entity.NotificationChannel;
import uz.educentor.notification.notification.entity.NotificationStatus;
import uz.educentor.notification.notification.repository.NotificationRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * PostgreSQL container, events handed to the router directly (no HTTP) and a movable clock. The webhook secret below is a
 * test value only.
 */
@ServiceIntegrationTest
@AutoConfigureMockMvc
@Import(NotificationIntegrationTest.ClockConfig.class)
@TestPropertySource(properties = "educentor.notification.telegram.webhook-secret=" + NotificationIntegrationTest.SECRET)
public abstract class NotificationIntegrationTest {

    public static final String SECRET = "test-webhook-token";
    public static final String SECRET_HEADER = "X-Telegram-Bot-Api-Secret-Token";
    protected static final Instant NOW = Instant.parse("2026-10-12T05:00:00Z");

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected ObjectMapper objectMapper;
    @Autowired
    protected MutableClock clock;
    @Autowired
    protected NotificationRepository notifications;
    @Autowired
    private JwtTokenService tokens;
    @Autowired
    private IdempotentConsumer consumer;
    @Autowired
    private UserReplicaService users;
    @Autowired
    private GroupReplicaService groups;
    @Autowired
    private NotificationEventRouter router;

    protected NotificationFixtures fx;

    @BeforeEach
    void setUpFixtures() {
        clock.set(NOW);
        fx = new NotificationFixtures(objectMapper, tokens, consumer, users, groups, router);
    }

    protected JsonNode data(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("data");
    }

    /** Links the user's Telegram the way a parent does: a code from the app, then /start CODE to the bot. */
    protected void linkTelegram(UUID userId, Role role, long chatId) throws Exception {
        String code = data(mockMvc.perform(post("/api/v1/telegram/link-code")
                        .header("Authorization", fx.bearer(userId, role)))
                .andExpect(status().isOk()).andReturn()).get("code").asText();
        mockMvc.perform(post("/api/v1/telegram/webhook").header(SECRET_HEADER, SECRET)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(fx.telegramUpdate(chatId, "/start " + code)))
                .andExpect(status().isOk());
    }

    protected List<Notification> of(UUID userId) {
        return notifications.findAll().stream().filter(n -> n.getUserId().equals(userId)).toList();
    }

    /** Waits until the asynchronous senders have recorded an outcome on every notification of the user. */
    protected List<Notification> awaitDelivered(UUID userId, int expected) {
        return awaitDelivered(userId, expected, Duration.ofSeconds(10));
    }

    protected List<Notification> awaitDelivered(UUID userId, int expected, Duration timeout) {
        await().atMost(timeout).until(() -> {
            List<Notification> mine = of(userId);
            return mine.size() == expected && mine.stream().noneMatch(n -> n.getStatus() == NotificationStatus.PENDING);
        });
        return of(userId);
    }

    protected static Notification on(List<Notification> list, NotificationChannel channel) {
        return list.stream().filter(n -> n.getChannel() == channel).findFirst()
                .orElseThrow(() -> new AssertionError("No " + channel + " notification in " + list));
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class ClockConfig {

        @Bean
        MutableClock clock() {
            return new MutableClock(NOW);
        }
    }
}
