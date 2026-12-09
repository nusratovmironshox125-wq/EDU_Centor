package uz.educentor.notification.telegram;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import uz.educentor.notification.support.NotificationIntegrationTest;
import uz.educentor.notification.telegram.client.HttpTelegramClient;
import uz.educentor.notification.telegram.client.TelegramApiException;
import uz.educentor.notification.telegram.client.TelegramClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The real HTTP client against a fake Bot API: retries 5xx, gives up on 4xx, never leaks the token.
 */
class TelegramResilienceIntegrationTest extends NotificationIntegrationTest {

    private static final String TOKEN = "123456:test-bot-token";
    private static final HttpServer BOT_API = start();
    private static final Deque<Integer> STATUSES = new ArrayDeque<>();
    private static final AtomicInteger CALLS = new AtomicInteger();

    @Autowired
    private TelegramClient telegram;

    @DynamicPropertySource
    static void telegram(DynamicPropertyRegistry registry) {
        registry.add("educentor.notification.telegram.bot-token", () -> TOKEN);
        registry.add("educentor.notification.telegram.api-url",
                () -> "http://127.0.0.1:" + BOT_API.getAddress().getPort());
        registry.add("resilience4j.retry.instances.telegram.wait-duration", () -> "10ms");
    }

    @BeforeEach
    void reset() {
        STATUSES.clear();
        CALLS.set(0);
    }

    @AfterAll
    static void stop() {
        BOT_API.stop(0);
    }

    @Test
    void withToken_usesHttpClient_andRetriesServerErrors() {
        assertThat(telegram.getClass().getName()).contains(HttpTelegramClient.class.getSimpleName())
                .doesNotContain("Logging");
        STATUSES.add(502);
        STATUSES.add(503);

        assertThat(telegram.sendMessage(42L, "Salom")).isTrue();
        assertThat(CALLS).hasValue(3);
    }

    @Test
    void clientError_isNotRetried_andMessageHasNoToken() {
        STATUSES.add(403);

        assertThatThrownBy(() -> telegram.sendMessage(42L, "Salom"))
                .isInstanceOf(TelegramApiException.class)
                .hasMessageContaining("403")
                .satisfies(ex -> assertThat(ex.getMessage()).doesNotContain(TOKEN));
        assertThat(CALLS).hasValue(1);
    }

    private static HttpServer start() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            server.createContext("/bot" + TOKEN + "/sendMessage", exchange -> {
                CALLS.incrementAndGet();
                Integer status = STATUSES.poll();
                byte[] body = "{\"ok\":true}".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(status == null ? 200 : status, body.length);
                exchange.getResponseBody().write(body);
                exchange.close();
            });
            server.start();
            return server;
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
