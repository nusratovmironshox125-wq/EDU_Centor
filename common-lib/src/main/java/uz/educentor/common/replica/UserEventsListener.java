package uz.educentor.common.replica;

import lombok.RequiredArgsConstructor;
import uz.educentor.common.messaging.EventEnvelope;
import uz.educentor.common.messaging.EventSubscriber;
import uz.educentor.common.messaging.Topics;

import java.util.Set;

/**
 * Keeps the user replica up to date from {@code edu.user} events.
 */
@RequiredArgsConstructor
public class UserEventsListener implements EventSubscriber {

    private final UserReplicaService replica;

    @Override
    public Set<String> topics() {
        return Set.of(Topics.USER);
    }

    @Override
    public void handle(EventEnvelope envelope) {
        replica.apply(envelope);
    }
}
