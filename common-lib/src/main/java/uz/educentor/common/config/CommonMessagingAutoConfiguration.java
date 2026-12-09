package uz.educentor.common.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.tracing.Tracer;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.kafka.KafkaAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.util.backoff.ExponentialBackOff;
import uz.educentor.common.messaging.EventEnvelopeReader;
import uz.educentor.common.messaging.EventPublisher;
import uz.educentor.common.messaging.IdempotentConsumer;
import uz.educentor.common.messaging.OutboxEventPublisher;
import uz.educentor.common.messaging.OutboxEventRepository;
import uz.educentor.common.messaging.OutboxProperties;
import uz.educentor.common.messaging.OutboxRelay;
import uz.educentor.common.tracing.MicrometerTraceParentSource;
import uz.educentor.common.tracing.TraceParentSource;
import uz.educentor.common.messaging.ProcessedEventRepository;
import uz.educentor.common.messaging.Topics;

import java.time.Clock;

/**
 * Outbox publisher and relay, idempotent consumer, and the Kafka error handler (3 retries with exponential
 * back-off, then {@code <topic>.DLT}).
 */
@AutoConfiguration(after = {CommonPersistenceAutoConfiguration.class, KafkaAutoConfiguration.class},
        afterName = "org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration")
@ConditionalOnBean(OutboxEventRepository.class)
@EnableScheduling
@EnableConfigurationProperties(OutboxProperties.class)
public class CommonMessagingAutoConfiguration {

    private static final long INITIAL_BACKOFF_MS = 1_000L;
    private static final double BACKOFF_MULTIPLIER = 2.0;
    private static final int MAX_RETRIES = 3;
    /** Let Kafka choose the DLT partition. */
    private static final int ANY_PARTITION = -1;

    @Bean
    @ConditionalOnMissingBean(EventPublisher.class)
    public OutboxEventPublisher outboxEventPublisher(OutboxEventRepository repository, ObjectMapper objectMapper,
                                                     Clock clock,
                                                     @Value("${spring.application.name}") String producer,
                                                     TraceParentSource traceParents) {
        return new OutboxEventPublisher(repository, objectMapper, clock, producer, traceParents);
    }

    @Bean
    @ConditionalOnMissingBean
    public TraceParentSource traceParentSource(ObjectProvider<Tracer> tracer) {
        Tracer current = tracer.getIfAvailable();
        return current == null ? TraceParentSource.none() : new MicrometerTraceParentSource(current);
    }

    @Bean
    @ConditionalOnBean(KafkaTemplate.class)
    @ConditionalOnProperty(prefix = "educentor.outbox", name = "relay-enabled", havingValue = "true",
            matchIfMissing = true)
    public OutboxRelay outboxRelay(OutboxEventRepository repository, KafkaTemplate<String, String> kafkaTemplate,
                                   OutboxProperties properties, Clock clock) {
        return new OutboxRelay(repository, kafkaTemplate, properties, clock);
    }

    @Bean
    @ConditionalOnMissingBean
    public EventEnvelopeReader eventEnvelopeReader(ObjectMapper objectMapper) {
        return new EventEnvelopeReader(objectMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    public IdempotentConsumer idempotentConsumer(ProcessedEventRepository repository, Clock clock) {
        return new IdempotentConsumer(repository, clock);
    }

    @Bean
    @ConditionalOnBean(KafkaTemplate.class)
    @ConditionalOnMissingBean(CommonErrorHandler.class)
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<Object, Object> kafkaTemplate) {
        var recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate,
                (record, ex) -> new TopicPartition(record.topic() + Topics.DEAD_LETTER_SUFFIX, ANY_PARTITION));
        var backOff = new ExponentialBackOff(INITIAL_BACKOFF_MS, BACKOFF_MULTIPLIER);
        backOff.setMaxAttempts(MAX_RETRIES);
        return new DefaultErrorHandler(recoverer, backOff);
    }
}
