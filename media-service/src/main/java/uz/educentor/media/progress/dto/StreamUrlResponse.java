package uz.educentor.media.progress.dto;

import uz.educentor.media.video.entity.VideoSource;

import java.time.Instant;
import java.util.UUID;

/**
 * Address to play plus where to continue. {@code expiresAt} is null for YouTube/Vimeo links.
 */
public record StreamUrlResponse(UUID videoId, VideoSource source, String url, Instant expiresAt,
                                Integer durationSec, int resumePositionSec) {
}
