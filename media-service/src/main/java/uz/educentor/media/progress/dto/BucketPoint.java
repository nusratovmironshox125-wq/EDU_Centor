package uz.educentor.media.progress.dto;

/**
 * Number of distinct students who watched minute {@code minute} (0 = first minute).
 */
public record BucketPoint(int minute, int viewers) {
}
