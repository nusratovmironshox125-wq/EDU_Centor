package uz.educentor.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import uz.educentor.common.messaging.EventPublisher;
import uz.educentor.common.messaging.OutboundEvent;
import uz.educentor.common.messaging.OutboxEventRepository;
import uz.educentor.common.messaging.Topics;
import uz.educentor.common.test.ServiceIntegrationTest;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks that the outbox lives in the service's own schema and that the native relay query finds it there.
 */
@ServiceIntegrationTest
class OutboxPersistenceIntegrationTest {

    @Autowired
    private EventPublisher publisher;
    @Autowired
    private OutboxEventRepository repository;
    @Autowired
    private TransactionTemplate transactions;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void publish_insideTransaction_storesEventInServiceSchema() {
        UUID aggregateId = UUID.randomUUID();

        transactions.executeWithoutResult(status -> publisher.publish(new OutboundEvent(
                Topics.USER, aggregateId.toString(), "user.created", 1, aggregateId, Map.of("ok", true))));

        Integer inAuthSchema = jdbc.queryForObject(
                "SELECT count(*) FROM auth.outbox_events WHERE message_key = ?", Integer.class,
                aggregateId.toString());
        assertThat(inAuthSchema).isEqualTo(1);
        var unpublished = transactions.execute(status -> repository.lockUnpublished(10));
        assertThat(unpublished).anyMatch(event -> event.getMessageKey().equals(aggregateId.toString()));
    }
}
