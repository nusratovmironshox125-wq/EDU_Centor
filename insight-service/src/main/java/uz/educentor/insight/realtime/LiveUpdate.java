package uz.educentor.insight.realtime;

import java.time.Instant;
import java.util.UUID;

/**
 * Sent on {@code /user/queue/updates}: the client reloads the dashboard or view it shows.
 */
public record LiveUpdate(String kind, UUID studentId, UUID groupId, Instant at) {
}
