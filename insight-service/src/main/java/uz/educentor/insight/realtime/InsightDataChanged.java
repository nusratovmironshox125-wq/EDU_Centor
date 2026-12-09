package uz.educentor.insight.realtime;

import java.util.UUID;

/**
 * Aggregates changed. After the transaction commits, dashboards are evicted from the cache and the people
 * concerned get a message on {@code /user/queue/updates}.
 *
 * @param kind      what changed: attendance, grade, assignment, payment, video, risk
 * @param studentId null when many students changed at once
 * @param groupId   null when many groups changed at once
 */
public record InsightDataChanged(String kind, UUID studentId, UUID groupId) {

    public static InsightDataChanged everything(String kind) {
        return new InsightDataChanged(kind, null, null);
    }
}
