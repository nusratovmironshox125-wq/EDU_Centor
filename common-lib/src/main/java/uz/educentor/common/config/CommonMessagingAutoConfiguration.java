package uz.educentor.common.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import feign.Request;
import io.micrometer.tracing.Tracer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cloud.openfeign.FeignClientBuilder;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import uz.educentor.common.messaging.EventDeliveryClient;
import uz.educentor.common.messaging.EventEnvelopeReader;
import uz.educentor.common.messaging.EventPublisher;
import uz.educentor.common.messaging.EventSubscriber;
import uz.educentor.common.messaging.EventsProperties;
import uz.educentor.common.messaging.IdempotentConsumer;
import uz.educentor.common.messaging.InternalEventsController;
import uz.educentor.common.messaging.InternalEventsToken;
import uz.educentor.common.messaging.OutboxDeliveryRepository;
import uz.educentor.common.messaging.OutboxEventPublisher;
import uz.educentor.common.messaging.OutboxEventRepository;
import uz.educentor.common.messaging.OutboxProperties;
import uz.educentor.common.messaging.OutboxRelay;
import uz.educentor.common.messaging.ProcessedEventRepository;
import uz.educentor.common.tracing.MicrometerTraceParentSource;
import uz.educentor.common.tracing.TraceParentSource;

import java.time.Clock;
import java.util.concurrent.TimeUnit;

/**
 * Events between services without a broker (ADR 0012): outbox publisher, the relay that delivers through
 * OpenFeign, the internal endpoint that receives, and the idempotent consumer behind it.
 */
@AutoConfiguration(after = CommonPersistenceAutoConfiguration.class,
        afterName = "org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration")
@ConditionalOnBean(OutboxEventRepository.class)
@EnableScheduling
@EnableConfigurationProperties({OutboxProperties.class, EventsProperties.class})
public class CommonMessagingAutoConfiguration {

    static final String FEIGN_CLIENT_NAME = "educentor-events";
    /** Never used: every call passes the receiver's base URL. A fixed URL keeps the load balancer out. */
    private static final String PLACEHOLDER_URL = "http://localhost";

    @Bean
    @ConditionalOnMissingBean(EventPublisher.class)
    public OutboxEventPublisher outboxEventPublisher(OutboxEventRepository events,
                                                     OutboxDeliveryRepository deliveries,
                                                     ObjectMapper objectMapper, Clock clock,
                                                     @Value("${spring.application.name}") String producer,
                                                     TraceParentSource traceParents) {
        return new OutboxEventPublisher(events, deliveries, objectMapper, clock, producer, traceParents);
    }

    @Bean
    @ConditionalOnMissingBean
    public TraceParentSource traceParentSource(ObjectProvider<Tracer> tracer) {
        Tracer current = tracer.getIfAvailable();
        return current == null ? TraceParentSource.none() : new MicrometerTraceParentSource(current);
    }

    @Bean
    @ConditionalOnMissingBean
    public InternalEventsToken internalEventsToken(EventsProperties events,
                                                   @Value("${educentor.jwt.secret:}") String jwtSecret) {
        return InternalEventsToken.of(events.token(), jwtSecret);
    }

    @Bean
    @ConditionalOnMissingBean
    public EventDeliveryClient eventDeliveryClient(ApplicationContext context, OutboxProperties properties) {
        Request.Options timeouts = new Request.Options(
                properties.connectTimeout().toMillis(), TimeUnit.MILLISECONDS,
                properties.readTimeout().toMillis(), TimeUnit.MILLISECONDS, false);
        return new FeignClientBuilder(context)
                .forType(EventDeliveryClient.class, FEIGN_CLIENT_NAME)
                .url(PLACEHOLDER_URL)
                .customize(builder -> builder.options(timeouts))
                .build();
    }

    @Bean
    @ConditionalOnProperty(prefix = "educentor.outbox", name = "relay-enabled", havingValue = "true",
            matchIfMissing = true)
    public OutboxRelay outboxRelay(OutboxDeliveryRepository deliveries, EventDeliveryClient client,
                                   EventsProperties events, InternalEventsToken token,
                                   OutboxProperties properties, Clock clock) {
        return new OutboxRelay(deliveries, client, events, token, properties, clock);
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
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    @ConditionalOnMissingBean
    public InternalEventsController internalEventsController(ObjectProvider<EventSubscriber> subscribers,
                                                             EventEnvelopeReader reader,
                                                             IdempotentConsumer idempotentConsumer,
                                                             InternalEventsToken token) {
        return new InternalEventsController(subscribers, reader, idempotentConsumer, token);
    }
}
