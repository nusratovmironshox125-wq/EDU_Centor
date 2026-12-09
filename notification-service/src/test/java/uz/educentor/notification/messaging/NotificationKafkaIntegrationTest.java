package uz.educentor.notification.messaging;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.TestPropertySource;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.utility.DockerImageName;
import uz.educentor.common.messaging.Topics;
import uz.educentor.common.security.Role;
import uz.educentor.notification.notification.entity.NotificationChannel;
import uz.educentor.notification.support.NotificationIntegrationTest;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Through a real broker: an event on {@code edu.attendance} becomes a notification, and a message that cannot be
 * read is retried and then parked in {@code edu.attendance.DLT} without blocking the next ones.
 */
@Import(NotificationKafkaIntegrationTest.KafkaConfig.class)
@TestPropertySource(properties = "spring.kafka.listener.auto-startup=true")
class NotificationKafkaIntegrationTest extends NotificationIntegrationTest {

    private static final String POISON = "this is not an event envelope";

    @Autowired
    private KafkaTemplate<String, String> kafka;
    @Autowired
    private ConsumerFactory<String, String> consumers;

    @Test
    void poisonMessage_goesToDeadLetterTopic_andNextEventIsStillHandled() throws Exception {
        UUID student = fx.user(Role.STUDENT);
        UUID parent = fx.user(Role.PARENT);
        fx.link(parent, student);
        UUID group = fx.group(fx.user(Role.TEACHER));

        kafka.send(Topics.ATTENDANCE, student.toString(), POISON).get();
        String event = objectMapper.writeValueAsString(fx.attendance(group, student, "ABSENT", null));
        kafka.send(Topics.ATTENDANCE, student.toString(), event).get();

        assertThat(awaitDelivered(parent, 1, Duration.ofSeconds(40))).singleElement()
                .satisfies(n -> assertThat(n.getChannel()).isEqualTo(NotificationChannel.IN_APP));
        assertThat(deadLetters(Topics.ATTENDANCE + Topics.DEAD_LETTER_SUFFIX, Duration.ofSeconds(30)))
                .contains(POISON);
    }

    private List<String> deadLetters(String topic, Duration timeout) {
        List<String> values = new ArrayList<>();
        try (Consumer<String, String> consumer = consumers.createConsumer("dlt-check-" + UUID.randomUUID(), null)) {
            consumer.subscribe(List.of(topic));
            Instant until = Instant.now().plus(timeout);
            while (values.isEmpty() && Instant.now().isBefore(until)) {
                for (ConsumerRecord<String, String> record : consumer.poll(Duration.ofMillis(500))) {
                    values.add(record.value());
                }
            }
        }
        return values;
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class KafkaConfig {

        @Bean
        @ServiceConnection
        KafkaContainer kafkaContainer() {
            return new KafkaContainer(DockerImageName.parse("apache/kafka:4.2.2"));
        }
    }
}
