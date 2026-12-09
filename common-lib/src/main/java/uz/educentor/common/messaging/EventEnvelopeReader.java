package uz.educentor.common.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;

/**
 * Turns a received request body into an {@link EventEnvelope} and its payload into a typed record.
 */
@RequiredArgsConstructor
public class EventEnvelopeReader {

    private final ObjectMapper objectMapper;

    public EventEnvelope read(String json) {
        try {
            return objectMapper.readValue(json, EventEnvelope.class);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Not an event envelope", ex);
        }
    }

    public <T> T payload(EventEnvelope envelope, Class<T> type) {
        try {
            return objectMapper.treeToValue(envelope.payload(), type);
        } catch (JsonProcessingException ex) {
            throw new IllegalArgumentException("Bad payload for " + envelope.eventType(), ex);
        }
    }
}
