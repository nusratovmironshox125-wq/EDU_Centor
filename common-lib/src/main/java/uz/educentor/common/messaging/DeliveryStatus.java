package uz.educentor.common.messaging;

/**
 * State of one event for one receiving service.
 */
public enum DeliveryStatus {
    /** Not delivered yet; the relay tries again at {@code next_attempt_at}. */
    PENDING,
    /** The receiver answered 2xx. */
    SENT,
    /** Given up: the receiver rejected the event, or it kept failing. Plays the role of a dead-letter queue. */
    FAILED
}
