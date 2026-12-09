package uz.educentor.common.messaging;

import feign.FeignException;
import feign.Request;
import feign.RetryableException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OutboxRelayTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");
    private static final int BATCH = 100;
    private static final int MAX_ATTEMPTS = 3;
    private static final URI INSIGHT_URL = URI.create("http://localhost:8086");
    private static final URI NOTIFICATION_URL = URI.create("http://localhost:8087");
    private static final InternalEventsToken TOKEN = InternalEventsToken.of("test-token", null);

    private final OutboxDeliveryRepository repository = mock(OutboxDeliveryRepository.class);
    private final EventDeliveryClient client = mock(EventDeliveryClient.class);
    private final OutboxRelay relay = new OutboxRelay(repository, client,
            new EventsProperties("http://localhost:{port}", Map.of(), null), TOKEN,
            new OutboxProperties(BATCH, List.of(Duration.ofSeconds(1), Duration.ofSeconds(5)), MAX_ATTEMPTS,
                    Duration.ofSeconds(1), Duration.ofSeconds(1)),
            Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void relay_receiverAnswers_marksDeliveriesSent() {
        OutboxDelivery first = delivery(EventRoutes.INSIGHT, event(null));
        OutboxDelivery second = delivery(EventRoutes.INSIGHT, event(null));
        when(repository.lockPending(BATCH)).thenReturn(List.of(first, second));

        relay.relay();

        assertThat(first.getStatus()).isEqualTo(DeliveryStatus.SENT);
        assertThat(first.getSentAt()).isEqualTo(NOW);
        assertThat(first.getAttempts()).isEqualTo(1);
        assertThat(second.getStatus()).isEqualTo(DeliveryStatus.SENT);
        verify(client).deliver(eq(INSIGHT_URL), anyMap(), eq(first.getEvent().getEnvelope()));
    }

    @Test
    @SuppressWarnings("unchecked")
    void relay_sendsTopicTokenAndStoredTraceParent() {
        String traceParent = "00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01";
        OutboxDelivery traced = delivery(EventRoutes.INSIGHT, event(traceParent));
        OutboxDelivery untraced = delivery(EventRoutes.NOTIFICATION, event(null));
        when(repository.lockPending(BATCH)).thenReturn(List.of(traced, untraced));

        relay.relay();

        ArgumentCaptor<Map<String, String>> headers = ArgumentCaptor.forClass(Map.class);
        verify(client).deliver(eq(INSIGHT_URL), headers.capture(), anyString());
        verify(client).deliver(eq(NOTIFICATION_URL), headers.capture(), anyString());
        assertThat(headers.getAllValues().getFirst())
                .containsEntry(InternalEvents.TOPIC_HEADER, Topics.ATTENDANCE)
                .containsEntry(InternalEvents.TOKEN_HEADER, "test-token")
                .containsEntry("traceparent", traceParent);
        assertThat(headers.getAllValues().get(1)).doesNotContainKey("traceparent");
    }

    @Test
    void relay_receiverDown_retriesLaterAndHoldsThatReceiversQueueOnly() {
        OutboxDelivery insightFirst = delivery(EventRoutes.INSIGHT, event(null));
        OutboxDelivery insightSecond = delivery(EventRoutes.INSIGHT, event(null));
        OutboxDelivery notification = delivery(EventRoutes.NOTIFICATION, event(null));
        when(repository.lockPending(BATCH)).thenReturn(List.of(insightFirst, insightSecond, notification));
        doThrow(connectionRefused()).when(client).deliver(eq(INSIGHT_URL), anyMap(), anyString());

        relay.relay();

        assertThat(insightFirst.getStatus()).isEqualTo(DeliveryStatus.PENDING);
        assertThat(insightFirst.getAttempts()).isEqualTo(1);
        assertThat(insightFirst.getNextAttemptAt()).isEqualTo(NOW.plusSeconds(1));
        assertThat(insightFirst.getLastError()).contains("Connection refused");
        assertThat(insightSecond.getAttempts()).isZero();
        verify(client, times(1)).deliver(eq(INSIGHT_URL), anyMap(), anyString());
        assertThat(notification.getStatus()).isEqualTo(DeliveryStatus.SENT);
    }

    @Test
    void relay_retryNotDueYet_skipsReceiverWithoutCallingIt() {
        OutboxDelivery waiting = delivery(EventRoutes.INSIGHT, event(null));
        waiting.retryAt(NOW.plusSeconds(30), "earlier failure");
        OutboxDelivery behind = delivery(EventRoutes.INSIGHT, event(null));
        when(repository.lockPending(BATCH)).thenReturn(List.of(waiting, behind));

        relay.relay();

        verify(client, never()).deliver(any(), anyMap(), anyString());
        assertThat(behind.getStatus()).isEqualTo(DeliveryStatus.PENDING);
    }

    @Test
    void relay_backoffGrowsAndLastStepRepeats() {
        OutboxDelivery delivery = delivery(EventRoutes.INSIGHT, event(null));
        when(repository.lockPending(BATCH)).thenReturn(List.of(delivery));
        doThrow(connectionRefused()).when(client).deliver(any(), anyMap(), anyString());

        Instant[] retries = new Instant[3];
        for (int i = 0; i < retries.length; i++) {
            OutboxRelay at = relayAt(delivery.getNextAttemptAt());
            at.relay();
            retries[i] = delivery.getNextAttemptAt();
        }

        assertThat(retries[0]).isEqualTo(NOW.plusSeconds(1));
        assertThat(retries[1]).isEqualTo(retries[0].plusSeconds(5));
        assertThat(retries[2]).isEqualTo(retries[1].plusSeconds(5));
        // a receiver that is down is never given up on
        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.PENDING);
    }

    @Test
    void relay_receiverRejectsEvent_marksFailedAndGoesOnWithTheNextOne() {
        OutboxDelivery poison = delivery(EventRoutes.NOTIFICATION, event(null));
        OutboxDelivery next = delivery(EventRoutes.NOTIFICATION, event(null));
        when(repository.lockPending(BATCH)).thenReturn(List.of(poison, next));
        doThrow(httpError(400)).when(client)
                .deliver(eq(NOTIFICATION_URL), anyMap(), eq(poison.getEvent().getEnvelope()));

        relay.relay();

        assertThat(poison.getStatus()).isEqualTo(DeliveryStatus.FAILED);
        assertThat(poison.getLastError()).startsWith("HTTP 400");
        assertThat(next.getStatus()).isEqualTo(DeliveryStatus.SENT);
    }

    @Test
    void relay_handlerKeepsFailing_givesUpAfterMaxAttempts() {
        OutboxDelivery delivery = delivery(EventRoutes.INSIGHT, event(null));
        when(repository.lockPending(BATCH)).thenReturn(List.of(delivery));
        doThrow(httpError(500)).when(client).deliver(any(), anyMap(), anyString());

        for (int i = 0; i < MAX_ATTEMPTS; i++) {
            relayAt(delivery.getNextAttemptAt()).relay();
        }

        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.FAILED);
        assertThat(delivery.getAttempts()).isEqualTo(MAX_ATTEMPTS);
    }

    private OutboxRelay relayAt(Instant now) {
        return new OutboxRelay(repository, client, new EventsProperties("http://localhost:{port}", Map.of(), null),
                TOKEN, new OutboxProperties(BATCH, List.of(Duration.ofSeconds(1), Duration.ofSeconds(5)),
                MAX_ATTEMPTS, Duration.ofSeconds(1), Duration.ofSeconds(1)), Clock.fixed(now, ZoneOffset.UTC));
    }

    private static OutboxEvent event(String traceParent) {
        UUID id = UUID.randomUUID();
        return new OutboxEvent(id, Topics.ATTENDANCE, "k", "attendance.marked", "{\"eventId\":\"" + id + "\"}",
                NOW, traceParent);
    }

    private static OutboxDelivery delivery(String target, OutboxEvent event) {
        return new OutboxDelivery(event, target, NOW);
    }

    private static Request request() {
        return Request.create(Request.HttpMethod.POST, "http://localhost/internal/events", Map.of(),
                new byte[0], StandardCharsets.UTF_8, null);
    }

    private static RetryableException connectionRefused() {
        return new RetryableException(-1, "Connection refused", Request.HttpMethod.POST, (Long) null, request());
    }

    private static FeignException httpError(int status) {
        return FeignException.errorStatus("EventDeliveryClient#deliver", feign.Response.builder()
                .status(status)
                .reason("error")
                .request(request())
                .headers(Map.of())
                .build());
    }
}
