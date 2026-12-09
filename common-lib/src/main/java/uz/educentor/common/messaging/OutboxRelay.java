package uz.educentor.common.messaging;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;
import uz.educentor.common.tracing.TraceParentSource;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Every second sends the pending {@code outbox_deliveries} to the receiving services through OpenFeign
 * ({@code POST /internal/events}).
 * <p>
 * A receiver gets its events in order: after a failed attempt the rest of that receiver's queue waits until the
 * retry is due (back-off {@code 1s, 5s, 30s, 2m, 5m, 5m, ...}); other receivers are not held up.
 * <ul>
 *     <li>receiver down, unreachable or not ready (no answer, 404, 502-504, ...): retried without a limit;</li>
 *     <li>receiver answered 500 (its handler failed): retried, FAILED after {@code maxAttempts};</li>
 *     <li>receiver answered 400 or 422 (it can never handle the event): FAILED at once.</li>
 * </ul>
 * FAILED rows stay in the table for inspection, and can be retried by setting them back to PENDING.
 */
@Slf4j
@RequiredArgsConstructor
public class OutboxRelay {

    private static final Set<Integer> REJECTED = Set.of(400, 422);
    private static final int HANDLER_FAILED = 500;

    private final OutboxDeliveryRepository deliveries;
    private final EventDeliveryClient client;
    private final EventsProperties events;
    private final InternalEventsToken token;
    private final OutboxProperties properties;
    private final Clock clock;

    @Scheduled(fixedDelayString = "${educentor.outbox.relay-interval:1s}")
    @Transactional
    public void relay() {
        Instant now = Instant.now(clock);
        List<OutboxDelivery> batch = deliveries.lockPending(properties.batchSize());
        Set<String> waiting = new HashSet<>();
        for (OutboxDelivery delivery : batch) {
            String target = delivery.getTargetService();
            if (waiting.contains(target)) {
                continue;
            }
            if (!delivery.isDue(now) || !deliver(delivery, now)) {
                // keep this receiver's order: its later events wait for the one in front
                waiting.add(target);
            }
        }
    }

    /**
     * @return {@code false} when the receiver's queue has to wait for a retry
     */
    private boolean deliver(OutboxDelivery delivery, Instant now) {
        OutboxEvent event = delivery.getEvent();
        try {
            client.deliver(events.baseUrl(delivery.getTargetService()), headers(event), event.getEnvelope());
            delivery.markSent(now);
            return true;
        } catch (FeignException ex) {
            return failed(delivery, event, ex, now);
        } catch (RuntimeException ex) {
            // anything below HTTP (bad URL, encoding): retry later like a transport error
            return failed(delivery, event, ex, now);
        }
    }

    private boolean failed(OutboxDelivery delivery, OutboxEvent event, RuntimeException ex, Instant now) {
        int status = ex instanceof FeignException feign ? feign.status() : -1;
        String error = status > 0 ? "HTTP " + status + ": " + ex.getMessage() : ex.toString();
        if (REJECTED.contains(status)
                || status == HANDLER_FAILED && delivery.getAttempts() + 1 >= properties.maxAttempts()) {
            delivery.markFailed(error);
            log.error("Event {} ({}) to {} FAILED after {} attempt(s): {}", event.getId(), event.getEventType(),
                    delivery.getTargetService(), delivery.getAttempts(), error);
            return true;
        }
        delivery.retryAt(now.plus(properties.backoffAfter(delivery.getAttempts() + 1)), error);
        log.warn("Event {} ({}) to {} not delivered (attempt {}), retry at {}: {}", event.getId(),
                event.getEventType(), delivery.getTargetService(), delivery.getAttempts(),
                delivery.getNextAttemptAt(), error);
        return false;
    }

    /** Carries the stored traceparent, so the receiver's span joins the trace of the original request. */
    private Map<String, String> headers(OutboxEvent event) {
        Map<String, String> headers = new HashMap<>();
        headers.put(InternalEvents.TOPIC_HEADER, event.getTopic());
        headers.put(InternalEvents.TOKEN_HEADER, token.value());
        if (event.getTraceParent() != null) {
            headers.put(TraceParentSource.HEADER, event.getTraceParent());
        }
        return headers;
    }
}
