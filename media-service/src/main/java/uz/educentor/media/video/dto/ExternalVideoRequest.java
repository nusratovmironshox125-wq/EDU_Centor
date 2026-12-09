package uz.educentor.media.video.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.UUID;

/**
 * A YouTube or Vimeo video added by link.
 */
public record ExternalVideoRequest(
        @NotBlank @Size(max = 200) String title,
        @NotBlank @Size(max = 1000) String url,
        UUID lessonId,
        @Positive Integer durationSec
) {
}
