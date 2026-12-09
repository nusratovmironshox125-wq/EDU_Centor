package uz.educentor.common.messaging;

/**
 * Kafka topic names shared by all services.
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

    public static final String DEAD_LETTER_SUFFIX = ".DLT";

    private Topics() {
    }
}
