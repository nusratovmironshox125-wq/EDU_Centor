package uz.educentor.common.messaging;

import java.util.Set;

/**
 * Handles the events of some topics in a receiving service. {@link InternalEventsController} calls it inside the
 * {@link IdempotentConsumer} transaction, so a handler runs at most once per event.
 * Throw {@link IllegalArgumentException} for an event that can never be handled (bad payload): the sender then
 * marks the delivery FAILED instead of retrying it.
 */
public interface EventSubscriber {

    Set<String> topics();

    void handle(EventEnvelope envelope);
}
