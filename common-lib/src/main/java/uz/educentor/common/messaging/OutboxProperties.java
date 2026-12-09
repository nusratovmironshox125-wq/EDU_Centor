package uz.educentor.common.messaging;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/**
 * Outbox relay settings.
 *
 * @param batchSize   rows sent per relay run
 * @param sendTimeout how long to wait for a Kafka acknowledgement
 */
@Validated
@ConfigurationProperties(prefix = "educentor.outbox")
public record OutboxProperties(
        @DefaultValue("100") @Positive int batchSize,
        @DefaultValue("10s") Duration sendTimeout
) {
}
