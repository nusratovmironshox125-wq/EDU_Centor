package uz.educentor.learning.quiz.scheduler;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import uz.educentor.learning.quiz.service.QuizAttemptService;

/**
 * BR-12: when the time of an attempt is over, the server submits it with the answers saved so far.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "educentor.learning", name = "quiz-auto-submit-enabled", havingValue = "true",
        matchIfMissing = true)
public class QuizAutoSubmitScheduler {

    private final QuizAttemptService attempts;

    @Scheduled(fixedDelayString = "${educentor.learning.quiz-auto-submit-delay}")
    public void submitExpired() {
        int submitted = attempts.autoSubmitExpired();
        if (submitted > 0) {
            log.info("Auto-submitted {} expired quiz attempts", submitted);
        }
    }
}
