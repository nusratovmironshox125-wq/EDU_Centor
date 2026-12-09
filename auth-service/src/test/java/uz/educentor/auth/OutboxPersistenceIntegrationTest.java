package uz.educentor.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import uz.educentor.common.messaging.DeliveryStatus;
import uz.educentor.common.messaging.EventPublisher;
import uz.educentor.common.messaging.EventRoutes;
import uz.educentor.common.messaging.OutboundEvent;
import uz.educentor.common.messaging.OutboxDelivery;
import uz.educentor.common.messaging.OutboxDeliveryRepository;
import uz.educentor.common.messaging.Topics;
import uz.educentor.common.test.ServiceIntegrationTest;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks that the outbox and its deliveries live in the service's own schema and that the native relay query
 * finds them there, oldest first for every receiver.
 */
@ServiceIntegrationTest
class OutboxPersistenceIntegrationTest {

    @Autowired
    private EventPublisher publisher;
    @Autowired
    private OutboxDeliveryRepository deliveries;
    @Autowired
    private TransactionTemplate transactions;
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void publish_insideTransaction_storesEventAndOneDeliveryPerReceiverInServiceSchema() {
        UUID first = UUID.randomUUID();
        UUID second = UUID.randomUUID();

        transactions.executeWithoutResult(status -> {
            publisher.publish(userCreated(first));
            publisher.publish(userCreated(second));
        });

        Integer inAuthSchema = jdbc.queryForObject(
                "SELECT count(*) FROM auth.outbox_events WHERE message_key = ?", Integer.class, first.toString());
        assertThat(inAuthSchema).isEqualTo(1);
        Integer pendingDeliveries = jdbc.queryForObject("""
                SELECT count(*) FROM auth.outbox_deliveries d JOIN auth.outbox_events e ON e.id = d.event_id
                WHERE e.message_key = ? AND d.status = 'PENDING'
                """, Integer.class, first.toString());
        assertThat(pendingDeliveries).isEqualTo(EventRoutes.subscribers(Topics.USER).size());

        List<String> academicQueue = transactions.execute(status -> deliveries.lockPending(1000).stream()
                .filter(delivery -> delivery.getTargetService().equals(EventRoutes.ACADEMIC))
                .map(OutboxDelivery::getEvent)
                .map(event -> event.getMessageKey())
                .filter(key -> key.equals(first.toString()) || key.equals(second.toString()))
                .toList());
        assertThat(academicQueue).containsExactly(first.toString(), second.toString());
        assertThat(deliveries.countByStatus(DeliveryStatus.PENDING)).isPositive();
    }

    private static OutboundEvent userCreated(UUID id) {
        return new OutboundEvent(Topics.USER, id.toString(), "user.created", 1, id, Map.of("ok", true));
    }
}
