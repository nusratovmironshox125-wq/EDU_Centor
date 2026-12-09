package uz.educentor.media.progress.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import uz.educentor.media.progress.service.ProgressService;

/**
 * BR-11: writes the Redis progress buffer to the database every minute.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "educentor.media", name = "progress-flush-enabled", havingValue = "true",
        matchIfMissing = true)
public class ProgressFlushScheduler {

    private final ProgressService progress;

    @Scheduled(fixedDelayString = "${educentor.media.progress-flush-delay}")
    public void flush() {
        int written = progress.flush();
        if (written > 0) {
            log.debug("Flushed video progress of {} students", written);
        }
    }
}
