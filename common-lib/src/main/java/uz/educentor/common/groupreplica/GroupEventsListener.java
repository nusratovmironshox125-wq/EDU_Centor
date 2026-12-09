package uz.educentor.common.groupreplica;

import lombok.RequiredArgsConstructor;
import uz.educentor.common.messaging.EventEnvelope;
import uz.educentor.common.messaging.EventSubscriber;
import uz.educentor.common.messaging.Topics;

import java.util.Set;

/**
 * Keeps the group replica up to date from {@code edu.group} and {@code edu.enrollment} events.
 */
@RequiredArgsConstructor
public class GroupEventsListener implements EventSubscriber {

    private final GroupReplicaService replica;

    @Override
    public Set<String> topics() {
        return Set.of(Topics.GROUP, Topics.ENROLLMENT);
    }

    @Override
    public void handle(EventEnvelope envelope) {
        replica.apply(envelope);
    }
}
