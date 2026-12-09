package uz.educentor.common.groupreplica;

/**
 * Spring application event, published inside the consumer transaction after an enrollment was applied to
 * {@code group_students}. Services react to it with {@code @EventListener} instead of a second event subscriber.
 *
 * @param student        the replica row after the change
 * @param previousStatus status before the change, {@code null} for a new row
 */
public record EnrollmentReplicaChanged(GroupStudent student, String previousStatus) {

    public boolean isNew() {
        return previousStatus == null;
    }
}
