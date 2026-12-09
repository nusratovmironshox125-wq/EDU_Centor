package uz.educentor.insight.realtime;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import uz.educentor.common.groupreplica.GroupDirectory;
import uz.educentor.common.replica.UserDirectory;
import uz.educentor.common.security.Role;
import uz.educentor.insight.dashboard.service.impl.DashboardCache;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * After aggregates are committed: clears cached dashboards and tells the people concerned (admins, the group's
 * teacher, the student and the parents) to refresh.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LiveUpdateNotifier {

    static final String UPDATES = "/queue/updates";

    private final CacheManager cacheManager;
    private final SimpMessagingTemplate messaging;
    private final UserDirectory users;
    private final GroupDirectory groups;
    private final Clock clock;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onChanged(InsightDataChanged change) {
        DashboardCache.ALL.stream().map(cacheManager::getCache).filter(Objects::nonNull).forEach(this::clear);
        LiveUpdate update = new LiveUpdate(change.kind(), change.studentId(), change.groupId(), Instant.now(clock));
        for (UUID recipient : recipients(change)) {
            try {
                messaging.convertAndSendToUser(recipient.toString(), UPDATES, update);
            } catch (RuntimeException ex) {
                log.warn("Live update to {} failed", recipient, ex);
            }
        }
    }

    /** Without Redis there is nothing cached, so a failed clear must not stop the live update. */
    private void clear(Cache cache) {
        try {
            cache.clear();
        } catch (RuntimeException ex) {
            log.warn("Could not clear cache {}: {}", cache.getName(), ex.getMessage());
        }
    }

    private Set<UUID> recipients(InsightDataChanged change) {
        Set<UUID> recipients = new LinkedHashSet<>(users.activeIdsWithRole(Role.ADMIN));
        if (change.groupId() != null) {
            groups.findGroup(change.groupId()).ifPresent(group -> recipients.add(group.getTeacherId()));
        }
        if (change.studentId() != null) {
            recipients.add(change.studentId());
            recipients.addAll(users.parentsOf(change.studentId()));
        }
        return recipients;
    }
}
