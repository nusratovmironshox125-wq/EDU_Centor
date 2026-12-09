package uz.educentor.common.messaging;

/**
 * Event topics shared by all services. A topic groups related event types; {@link EventRoutes} says which
 * services receive each topic.
 */
public final class Topics {

    public static final String USER = "edu.user";
    public static final String GROUP = "edu.group";
    public static final String ENROLLMENT = "edu.enrollment";
    public static final String ATTENDANCE = "edu.attendance";
    public static final String LEARNING = "edu.learning";
    public static final String BILLING = "edu.billing";
    public static final String VIDEO = "edu.video";
    public static final String INSIGHT = "edu.insight";

    private Topics() {
    }
}
