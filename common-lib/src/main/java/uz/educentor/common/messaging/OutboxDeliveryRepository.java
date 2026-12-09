package uz.educentor.common.messaging;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OutboxDeliveryRepository extends JpaRepository<OutboxDelivery, Long> {

    /**
     * The oldest {@code limit} pending deliveries of every receiver, ordered by receiver and then by {@code id},
     * locked so that two relay runs never send the same row twice.
     */
    @Query(value = """
            SELECT d.* FROM {h-schema}outbox_deliveries d
            WHERE d.id IN (
                SELECT ranked.id FROM (
                    SELECT p.id, row_number() OVER (PARTITION BY p.target_service ORDER BY p.id) AS position
                    FROM {h-schema}outbox_deliveries p
                    WHERE p.status = 'PENDING'
                ) ranked
                WHERE ranked.position <= :limit
            )
            ORDER BY d.target_service, d.id
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<OutboxDelivery> lockPending(@Param("limit") int limit);

    long countByStatus(DeliveryStatus status);
}
