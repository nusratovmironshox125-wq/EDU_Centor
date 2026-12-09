package uz.educentor.academic.replica;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import uz.educentor.common.messaging.EventEnvelope;
import uz.educentor.common.messaging.IdempotentConsumer;
import uz.educentor.common.replica.UserProfileRepository;
import uz.educentor.common.replica.UserReplicaService;
import uz.educentor.common.test.ServiceIntegrationTest;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The academic replica of auth users: applying the same event twice changes nothing.
 */
@ServiceIntegrationTest
class UserReplicaIntegrationTest {

    @Autowired
    private IdempotentConsumer consumer;
    @Autowired
    private UserReplicaService replica;
    @Autowired
    private UserProfileRepository profiles;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void userCreated_deliveredTwice_appliedOnce() {
        UUID userId = UUID.randomUUID();
        EventEnvelope envelope = envelope(UserReplicaService.USER_CREATED, userId, Map.of(
                "userId", userId, "fullName", "Ali Valiyev", "email", "ali@example.com",
                "role", "STUDENT", "active", true));
        AtomicInteger calls = new AtomicInteger();

        boolean first = consumer.process(envelope, e -> {
            calls.incrementAndGet();
            replica.apply(e);
        });
        boolean second = consumer.process(envelope, e -> {
            calls.incrementAndGet();
            replica.apply(e);
        });

        assertThat(first).isTrue();
        assertThat(second).isFalse();
        assertThat(calls).hasValue(1);
        assertThat(profiles.findById(userId)).get()
                .satisfies(p -> assertThat(p.getFullName()).isEqualTo("Ali Valiyev"));
    }

    @Test
    void parentLinkedThenUnlinked_updatesParentsOf() {
        UUID parentId = UUID.randomUUID();
        UUID studentId = UUID.randomUUID();
        Map<String, Object> link = Map.of("parentId", parentId, "studentId", studentId);

        consumer.process(envelope(UserReplicaService.PARENT_LINKED, studentId, link), replica::apply);
        assertThat(replica.parentsOf(studentId)).containsExactly(parentId);

        consumer.process(envelope(UserReplicaService.PARENT_UNLINKED, studentId, link), replica::apply);
        assertThat(replica.parentsOf(studentId)).isEmpty();
    }

    private EventEnvelope envelope(String type, UUID aggregateId, Map<String, Object> payload) {
        return new EventEnvelope(UUID.randomUUID(), type, 1, Instant.now(), "auth-service", aggregateId,
                objectMapper.valueToTree(payload));
    }
}
