package uz.educentor.media.progress.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

/**
 * Sent by the player every 10 seconds (BR-11).
 *
 * @param positionSec current position
 * @param durationSec length known to the player; the stored length of the video wins when it is set
 */
public record ProgressRequest(@NotNull @PositiveOrZero Integer positionSec, @Positive Integer durationSec) {
}
