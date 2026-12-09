package uz.educentor.media.progress.buffer;

import java.time.Instant;

/**
 * Latest buffered state of one student on one video.
 *
 * @param positionSec        position of the last report
 * @param furthestPositionSec furthest position reported since the buffer entry was created
 * @param durationSec        length reported by the player (0 if unknown)
 * @param watchedAt          time of the last report
 */
public record ProgressSnapshot(int positionSec, int furthestPositionSec, int durationSec, Instant watchedAt) {
}
