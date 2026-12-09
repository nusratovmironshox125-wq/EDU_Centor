package uz.educentor.common.messaging;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import java.net.URI;
import java.util.Map;

/**
 * OpenFeign client of {@link InternalEventsController}. The first argument is the receiver's base URL, so one
 * client serves every receiving service.
 */
public interface EventDeliveryClient {

    /**
     * @param headers  {@link InternalEvents#TOPIC_HEADER}, {@link InternalEvents#TOKEN_HEADER} and, when the event
     *                 was stored inside a traced request, {@code traceparent}
     * @param envelope the {@link EventEnvelope} as stored in {@code outbox_events}
     */
    @PostMapping(value = InternalEvents.PATH, consumes = MediaType.APPLICATION_JSON_VALUE)
    void deliver(URI baseUrl, @RequestHeader Map<String, String> headers, @RequestBody String envelope);
}
