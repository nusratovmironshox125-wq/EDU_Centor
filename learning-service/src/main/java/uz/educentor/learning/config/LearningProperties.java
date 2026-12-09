package uz.educentor.learning.config;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.Set;

/**
 * @param maxSubmissionSize     largest file a student may upload
 * @param allowedContentTypes   MIME types accepted for file submissions
 * @param quizAutoSubmitDelay   how often expired quiz attempts are submitted by the scheduler
 */
@Validated
@ConfigurationProperties(prefix = "educentor.learning")
public record LearningProperties(
        @NotNull DataSize maxSubmissionSize,
        @NotEmpty Set<String> allowedContentTypes,
        @NotNull Duration quizAutoSubmitDelay
) {
}
