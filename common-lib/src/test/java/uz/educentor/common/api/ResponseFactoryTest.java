package uz.educentor.common.api;

import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ResponseFactoryTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");
    private final ResponseFactory factory = new ResponseFactory(Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void ok_withData_returnsSuccessEnvelopeWithClockTimestamp() {
        ApiResponse<String> response = factory.ok("payload");

        assertThat(response.success()).isTrue();
        assertThat(response.message()).isEqualTo("OK");
        assertThat(response.data()).isEqualTo("payload");
        assertThat(response.errors()).isNull();
        assertThat(response.timestamp()).isEqualTo(NOW);
    }

    @Test
    void error_withFieldErrors_returnsFailureEnvelope() {
        var errors = List.of(new FieldErrorDetail("capacity", "must be greater than 0"));

        ApiResponse<Void> response = factory.error("Validation failed", errors);

        assertThat(response.success()).isFalse();
        assertThat(response.data()).isNull();
        assertThat(response.errors()).containsExactlyElementsOf(errors);
    }

    @Test
    void pageResponse_fromPageWithMapper_copiesPagingData() {
        var page = new PageImpl<>(List.of(1, 2), PageRequest.of(1, 2), 5);

        PageResponse<String> response = PageResponse.from(page, String::valueOf);

        assertThat(response.content()).containsExactly("1", "2");
        assertThat(response.page()).isEqualTo(1);
        assertThat(response.size()).isEqualTo(2);
        assertThat(response.totalElements()).isEqualTo(5);
        assertThat(response.totalPages()).isEqualTo(3);
        assertThat(response.first()).isFalse();
        assertThat(response.last()).isFalse();
    }
}
