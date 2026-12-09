package uz.educentor.common.tracing;

import java.util.Optional;

/**
 * The W3C {@code traceparent} of the current request, stored with an outbox row so the receiving service continues
 * the same trace after the relay delivers the event later.
 */
@FunctionalInterface
public interface TraceParentSource {

    /** The HTTP header the receiving service reads (W3C trace context). */
    String HEADER = "traceparent";

    Optional<String> current();

    static TraceParentSource none() {
        return Optional::empty;
    }
}
