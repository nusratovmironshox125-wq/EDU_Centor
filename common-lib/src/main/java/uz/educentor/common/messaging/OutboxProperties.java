package uz.educentor.common.messaging;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;

/**
 * Outbox relay settings.
 *
 * @param batchSize      pending deliveries taken per receiver in one relay run
 * @param retryBackoff   wait before the 1st, 2nd, ... retry; the last value repeats
 * @param maxAttempts    a receiver that keeps answering 500 gets this many attempts, then the delivery is FAILED.
 *                       A receiver that is down or unreachable is retried without a limit.
 * @param connectTimeout HTTP connect timeout towards a receiver
 * @param readTimeout    HTTP read timeout towards a receiver
 */
@Validated
@ConfigurationProperties(prefix = "educentor.outbox")
public record OutboxProperties(
        @DefaultValue("100") @Positive int batchSize,
        @DefaultValue({"1s", "5s", "30s", "2m", "5m"}) @NotEmpty List<Duration> retryBackoff,
        @DefaultValue("8") @Positive int maxAttempts,
        @DefaultValue("2s") Duration connectTimeout,
        @DefaultValue("10s") Duration readTimeout
) {

    /**
     * @param failedAttempts attempts made so far, at least 1
     * @return how long to wait before the next attempt
     */
    public Duration backoffAfter(int failedAttempts) {
        int index = Math.min(Math.max(failedAttempts, 1), retryBackoff.size()) - 1;
        return retryBackoff.get(index);
    }
}
