package uz.educentor.common.messaging;

import java.util.List;
import java.util.Map;

/**
 * Who receives which topic, and the port of every service. This is the same table as in {@code docs/events.md}:
 * change both together.
 */
public final class EventRoutes {

    public static final String AUTH = "auth-service";
    public static final String ACADEMIC = "academic-service";
    public static final String LEARNING = "learning-service";
    public static final String MEDIA = "media-service";
    public static final String BILLING = "billing-service";
    public static final String INSIGHT = "insight-service";
    public static final String NOTIFICATION = "notification-service";

    /** Services that keep the group and enrollment replica. */
    private static final List<String> GROUP_REPLICAS = List.of(LEARNING, MEDIA, BILLING, INSIGHT, NOTIFICATION);

    private static final Map<String, List<String>> SUBSCRIBERS = Map.of(
            Topics.USER, List.of(ACADEMIC, LEARNING, MEDIA, BILLING, INSIGHT, NOTIFICATION),
            Topics.GROUP, GROUP_REPLICAS,
            Topics.ENROLLMENT, GROUP_REPLICAS,
            Topics.ATTENDANCE, List.of(INSIGHT, NOTIFICATION),
            Topics.LEARNING, List.of(INSIGHT, NOTIFICATION),
            Topics.BILLING, List.of(INSIGHT, NOTIFICATION),
            Topics.VIDEO, List.of(INSIGHT),
            Topics.INSIGHT, List.of(NOTIFICATION));

    private static final Map<String, Integer> PORTS = Map.of(
            AUTH, 8081,
            ACADEMIC, 8082,
            LEARNING, 8083,
            MEDIA, 8084,
            BILLING, 8085,
            INSIGHT, 8086,
            NOTIFICATION, 8087);

    private EventRoutes() {
    }

    /**
     * @return the services that receive events of this topic, empty for an unknown topic
     */
    public static List<String> subscribers(String topic) {
        return SUBSCRIBERS.getOrDefault(topic, List.of());
    }

    /**
     * @throws IllegalArgumentException for a service that is not part of the platform
     */
    public static int port(String service) {
        Integer port = PORTS.get(service);
        if (port == null) {
            throw new IllegalArgumentException("Unknown service " + service);
        }
        return port;
    }
}
