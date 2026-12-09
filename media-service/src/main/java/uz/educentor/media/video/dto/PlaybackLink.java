package uz.educentor.media.video.dto;

import uz.educentor.media.video.entity.VideoSource;

import java.time.Instant;
import java.util.UUID;

/**
 * Where the player loads the video from. {@code expiresAt} is set only for signed links to uploads.
 */
public record PlaybackLink(UUID videoId, VideoSource source, String url, Instant expiresAt, Integer durationSec) {
}
