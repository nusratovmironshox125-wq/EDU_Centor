package uz.educentor.common.tracing;

import io.micrometer.tracing.Span;
import io.micrometer.tracing.TraceContext;
import io.micrometer.tracing.Tracer;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MicrometerTraceParentSourceTest {

    private final Tracer tracer = mock(Tracer.class);
    private final MicrometerTraceParentSource source = new MicrometerTraceParentSource(tracer);

    @Test
    void sampledSpan_givesW3cTraceParent() {
        span("0af7651916cd43dd8448eb211c80319c", "b7ad6b7169203331", true);

        assertThat(source.current()).hasValue("00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01");
    }

    @Test
    void noSpanOrNoopIds_giveNothing() {
        assertThat(source.current()).isEmpty();

        span("", "", null);
        assertThat(source.current()).isEmpty();
    }

    @Test
    void noopTracer_givesNothing() {
        assertThat(new MicrometerTraceParentSource(Tracer.NOOP).current()).isEmpty();
        assertThat(TraceParentSource.none().current()).isEmpty();
    }

    private void span(String traceId, String spanId, Boolean sampled) {
        Span span = mock(Span.class);
        TraceContext context = mock(TraceContext.class);
        when(tracer.currentSpan()).thenReturn(span);
        when(span.context()).thenReturn(context);
        when(context.traceId()).thenReturn(traceId);
        when(context.spanId()).thenReturn(spanId);
        when(context.sampled()).thenReturn(sampled);
    }
}
