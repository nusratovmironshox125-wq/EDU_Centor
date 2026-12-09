package uz.educentor.media.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.time.ZoneId;
import java.util.Set;

/**
 * @param zone                  time zone of the center: "one video.watched per day" uses its calendar day
 * @param maxMaterialSize       largest material file (NFR-09: 50 MB)
 * @param maxVideoSize          largest video file (NFR-09: 500 MB)
 * @param streamUrlTtl          lifetime of a signed video link (10 minutes)
 * @param progressFlushDelay    how often the Redis progress buffer is written to the database (BR-11: 1 minute)
 * @param completionPercent     watched share from which a video counts as completed (BR-11: 90)
 * @param materialContentTypes  MIME types accepted for materials
 * @param videoContentTypes     MIME types accepted for uploaded videos
 * @param externalVideoHosts    hosts accepted for video links (YouTube, Vimeo)
 */
@Validated
@ConfigurationProperties(prefix = "educentor.media")
public record MediaProperties(
        @NotNull ZoneId zone,
        @NotNull DataSize maxMaterialSize,
        @NotNull DataSize maxVideoSize,
        @NotNull Duration streamUrlTtl,
        @NotNull Duration progressFlushDelay,
        @Min(1) @Max(100) int completionPercent,
        @NotEmpty Set<String> materialContentTypes,
        @NotEmpty Set<String> videoContentTypes,
        @NotEmpty Set<String> externalVideoHosts
) {
}
