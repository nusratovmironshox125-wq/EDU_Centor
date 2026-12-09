package uz.educentor.common.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class InternalEventsControllerTest {

    private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");
    private static final InternalEventsToken TOKEN = InternalEventsToken.of(null, "x".repeat(32));

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
    private final ProcessedEventRepository processed = mock(ProcessedEventRepository.class);
    private final List<EventEnvelope> handled = new ArrayList<>();
    private MockMvc mvc;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        EventSubscriber attendance = new EventSubscriber() {
            @Override
            public Set<String> topics() {
                return Set.of(Topics.ATTENDANCE);
            }

            @Override
            public void handle(EventEnvelope envelope) {
                if (envelope.payload().has("broken")) {
                    throw new IllegalArgumentException("Bad payload for " + envelope.eventType());
                }
                if (envelope.payload().has("crash")) {
                    throw new IllegalStateException("database is down");
                }
                handled.add(envelope);
            }
        };
        ObjectProvider<EventSubscriber> subscribers = mock(ObjectProvider.class);
        when(subscribers.orderedStream()).thenAnswer(call -> Stream.of(attendance));
        var controller = new InternalEventsController(subscribers, new EventEnvelopeReader(objectMapper),
                new IdempotentConsumer(processed, Clock.fixed(NOW, ZoneOffset.UTC)), TOKEN);
        mvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void receive_validEvent_runsSubscriberAndRemembersEvent() throws Exception {
        EventEnvelope envelope = envelope("{\"studentId\":\"" + UUID.randomUUID() + "\"}");

        send(Topics.ATTENDANCE, TOKEN.value(), json(envelope)).andExpect(status().isNoContent());

        assertThat(handled).singleElement().extracting(EventEnvelope::eventId).isEqualTo(envelope.eventId());
        verify(processed).save(any(ProcessedEvent.class));
    }

    @Test
    void receive_duplicate_isAcknowledgedWithoutRunningSubscriber() throws Exception {
        EventEnvelope envelope = envelope("{}");
        when(processed.existsById(envelope.eventId())).thenReturn(true);

        send(Topics.ATTENDANCE, TOKEN.value(), json(envelope)).andExpect(status().isNoContent());

        assertThat(handled).isEmpty();
    }

    @Test
    void receive_wrongOrMissingToken_isUnauthorized() throws Exception {
        send(Topics.ATTENDANCE, "guess", json(envelope("{}"))).andExpect(status().isUnauthorized());
        send(Topics.ATTENDANCE, null, json(envelope("{}"))).andExpect(status().isUnauthorized());
        assertThat(handled).isEmpty();
    }

    @Test
    void receive_topicNotSubscribed_isUnprocessable() throws Exception {
        send(Topics.VIDEO, TOKEN.value(), json(envelope("{}"))).andExpect(status().isUnprocessableEntity());
    }

    @Test
    void receive_notAnEnvelope_isBadRequest() throws Exception {
        send(Topics.ATTENDANCE, TOKEN.value(), "this is not an event envelope").andExpect(status().isBadRequest());
    }

    @Test
    void receive_badPayload_isBadRequest() throws Exception {
        send(Topics.ATTENDANCE, TOKEN.value(), json(envelope("{\"broken\":true}")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void receive_handlerCrashes_errorReachesTheSenderForRetry() {
        String body = json(envelope("{\"crash\":true}"));

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> send(Topics.ATTENDANCE, TOKEN.value(), body))
                .hasRootCauseInstanceOf(IllegalStateException.class);
    }

    private ResultActions send(String topic, String token, String body) throws Exception {
        var request = post(InternalEvents.PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .header(InternalEvents.TOPIC_HEADER, topic)
                .content(body);
        if (token != null) {
            request.header(InternalEvents.TOKEN_HEADER, token);
        }
        return mvc.perform(request);
    }

    private EventEnvelope envelope(String payload) {
        try {
            return new EventEnvelope(UUID.randomUUID(), "attendance.marked", 1, NOW, "academic-service",
                    UUID.randomUUID(), objectMapper.readTree(payload));
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }

    private String json(EventEnvelope envelope) {
        try {
            return objectMapper.writeValueAsString(envelope);
        } catch (Exception ex) {
            throw new IllegalStateException(ex);
        }
    }
}
