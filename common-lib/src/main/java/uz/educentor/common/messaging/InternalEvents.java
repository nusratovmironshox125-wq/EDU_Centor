package uz.educentor.common.messaging;

/**
 * The HTTP contract between {@link OutboxRelay} and {@link InternalEventsController}.
 */
public final class InternalEvents {

    /** Not routed by the gateway: only services inside the network reach it. */
    public static final String PATH = "/internal/events";
    public static final String TOPIC_HEADER = "X-Event-Topic";
    public static final String TOKEN_HEADER = "X-Internal-Token";

    private InternalEvents() {
    }
}
