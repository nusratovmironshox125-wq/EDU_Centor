package uz.educentor.common.messaging;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EventsPropertiesTest {

    @Test
    void baseUrl_localTemplate_usesServicePort() {
        var events = new EventsProperties("http://localhost:{port}", Map.of(), null);

        assertThat(events.baseUrl(EventRoutes.NOTIFICATION)).isEqualTo(URI.create("http://localhost:8087"));
    }

    @Test
    void baseUrl_dockerTemplate_usesServiceName() {
        var events = new EventsProperties("http://{service}:{port}", Map.of(), null);

        assertThat(events.baseUrl(EventRoutes.INSIGHT)).isEqualTo(URI.create("http://insight-service:8086"));
    }

    @Test
    void baseUrl_explicitUrl_winsOverTemplate() {
        URI custom = URI.create("http://10.0.0.5:9000");
        var events = new EventsProperties("http://localhost:{port}", Map.of(EventRoutes.BILLING, custom), null);

        assertThat(events.baseUrl(EventRoutes.BILLING)).isEqualTo(custom);
    }

    @Test
    void routes_everySubscriberHasAPort_andUnknownServiceIsRejected() {
        for (String topic : List.of(Topics.USER, Topics.GROUP, Topics.ENROLLMENT, Topics.ATTENDANCE,
                Topics.LEARNING, Topics.BILLING, Topics.VIDEO, Topics.INSIGHT)) {
            assertThat(EventRoutes.subscribers(topic)).isNotEmpty()
                    .allSatisfy(service -> assertThat(EventRoutes.port(service)).isBetween(8081, 8087));
        }
        assertThat(EventRoutes.subscribers(Topics.USER)).doesNotContain(EventRoutes.AUTH);
        assertThatThrownBy(() -> EventRoutes.port("kafka")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void outboxBackoff_lastStepRepeats() {
        var outbox = new OutboxProperties(100, List.of(Duration.ofSeconds(1), Duration.ofMinutes(5)), 8,
                Duration.ofSeconds(2), Duration.ofSeconds(10));

        assertThat(outbox.backoffAfter(1)).isEqualTo(Duration.ofSeconds(1));
        assertThat(outbox.backoffAfter(2)).isEqualTo(Duration.ofMinutes(5));
        assertThat(outbox.backoffAfter(9)).isEqualTo(Duration.ofMinutes(5));
    }
}
