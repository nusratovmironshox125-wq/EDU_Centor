package uz.educentor.common.tracing;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.TraceContext;
import io.micrometer.tracing.Tracer;

import java.util.Optional;

/**
 * Builds {@code 00-<traceId>-<spanId>-<flags>} from the Micrometer tracer's current span.
 */
public class MicrometerTraceParentSource implements TraceParentSource {

    private static final int TRACE_ID_LENGTH = 32;
    private static final int SPAN_ID_LENGTH = 16;

    private final Tracer tracer;

    public MicrometerTraceParentSource(Tracer tracer) {
        this.tracer = tracer;
    }

    @Override
    public Optional<String> current() {
        Span span = tracer.currentSpan();
        if (span == null) {
            return Optional.empty();
        }
        TraceContext context = span.context();
        String traceId = context.traceId();
        String spanId = context.spanId();
        // The no-op tracer (tests, tracing off) returns empty ids.
        if (traceId == null || traceId.length() != TRACE_ID_LENGTH || spanId == null
                || spanId.length() != SPAN_ID_LENGTH) {
            return Optional.empty();
        }
        String flags = Boolean.TRUE.equals(context.sampled()) ? "01" : "00";
        return Optional.of("00-" + traceId + "-" + spanId + "-" + flags);
    }
}
