package uz.educentor.common.messaging;

/**
 * Publishes a domain event. Implementations must join the caller's transaction.
 */
public interface EventPublisher {

    void publish(OutboundEvent event);
}
