package uz.educentor.common.messaging;

import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Receives events from the other services' outbox relays and hands them to this service's
 * {@link EventSubscriber}s, at most once per {@code eventId}.
 * <ul>
 *     <li>204: handled, or already handled before (duplicate)</li>
 *     <li>400: the event can never be handled (not an envelope, bad payload): the sender stops retrying</li>
 *     <li>401: wrong {@link InternalEvents#TOKEN_HEADER}</li>
 *     <li>422: this service does not receive the topic (routing mistake): the sender stops retrying</li>
 *     <li>500: the handler failed: the sender retries with back-off</li>
 * </ul>
 */
@Slf4j
@Hidden
@RestController
@RequiredArgsConstructor
public class InternalEventsController {

    private final ObjectProvider<EventSubscriber> subscribers;
    private final EventEnvelopeReader reader;
    private final IdempotentConsumer idempotentConsumer;
    private final InternalEventsToken token;

    @PostMapping(path = InternalEvents.PATH, consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> receive(@RequestHeader(InternalEvents.TOPIC_HEADER) String topic,
                                        @RequestHeader(name = InternalEvents.TOKEN_HEADER, required = false)
                                        String presentedToken,
                                        @RequestBody String body) {
        if (!token.matches(presentedToken)) {
            return status(HttpStatus.UNAUTHORIZED);
        }
        List<EventSubscriber> handlers = subscribers.orderedStream()
                .filter(subscriber -> subscriber.topics().contains(topic))
                .toList();
        if (handlers.isEmpty()) {
            log.warn("Received an event of topic {} that this service does not subscribe to", topic);
            return status(HttpStatus.UNPROCESSABLE_ENTITY);
        }
        EventEnvelope envelope;
        try {
            envelope = reader.read(body);
        } catch (IllegalArgumentException ex) {
            log.warn("Rejected a message on {} that is not an event envelope: {}", topic, ex.getMessage());
            return status(HttpStatus.BAD_REQUEST);
        }
        try {
            idempotentConsumer.process(envelope, event -> handlers.forEach(handler -> handler.handle(event)));
        } catch (IllegalArgumentException ex) {
            log.warn("Rejected event {} ({}): {}", envelope.eventId(), envelope.eventType(), ex.getMessage());
            return status(HttpStatus.BAD_REQUEST);
        }
        return ResponseEntity.noContent().build();
    }

    private static ResponseEntity<Void> status(HttpStatus status) {
        return ResponseEntity.status(status).build();
    }
}
