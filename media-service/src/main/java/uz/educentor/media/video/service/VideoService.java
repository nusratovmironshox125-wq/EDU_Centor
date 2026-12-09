package uz.educentor.media.video.service;

import org.springframework.web.multipart.MultipartFile;
import uz.educentor.media.video.dto.ExternalVideoRequest;
import uz.educentor.media.video.dto.PlaybackLink;
import uz.educentor.media.video.dto.VideoResponse;
import uz.educentor.media.video.entity.Video;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface VideoService {

    /** Staff of the group: stores the file (up to 500 MB). */
    VideoResponse upload(UUID groupId, String title, UUID lessonId, Integer durationSec, MultipartFile file);

    /** Staff of the group: a YouTube or Vimeo link. */
    VideoResponse addExternal(UUID groupId, ExternalVideoRequest request);

    /** Members of the group. */
    List<VideoResponse> list(UUID groupId);

    /** Members of the group: a signed link (uploads) or the external link. */
    PlaybackLink playback(UUID videoId);

    /** The video, if the current user is a member of its group. */
    Video getViewable(UUID videoId);

    /** The video, if the current user is staff of its group. */
    Video getManaged(UUID videoId);

    /** No access check, for background jobs. */
    Optional<Video> find(UUID videoId);

    void delete(UUID videoId);
}
