package uz.educentor.common.tracing;

import java.util.Optional;

/**
 * The W3C {@code traceparent} of the current request, stored with an outbox row so the Kafka consumer continues
 * the same trace after the relay sends the event later.
 */
@FunctionalInterface
public interface TraceParentSource {

    /** The header name Kafka consumers read (W3C trace context). */
    String HEADER = "traceparent";

    Optional<String> current();

    static TraceParentSource none() {
        return Optional::empty;
    }
}
