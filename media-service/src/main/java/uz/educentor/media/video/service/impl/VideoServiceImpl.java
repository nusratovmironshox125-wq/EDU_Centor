package uz.educentor.media.video.service.impl;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import uz.educentor.common.exception.BusinessException;
import uz.educentor.common.exception.ResourceNotFoundException;
import uz.educentor.common.groupreplica.GroupAccessGuard;
import uz.educentor.common.security.AuthenticatedUser;
import uz.educentor.media.config.MediaConfig;
import uz.educentor.media.config.MediaProperties;
import uz.educentor.media.domain.ExternalVideoLink;
import uz.educentor.media.domain.UploadPolicy;
import uz.educentor.media.storage.StoredObjects;
import uz.educentor.media.video.dto.ExternalVideoRequest;
import uz.educentor.media.video.dto.PlaybackLink;
import uz.educentor.media.video.dto.VideoResponse;
import uz.educentor.media.video.entity.Video;
import uz.educentor.media.video.entity.VideoSource;
import uz.educentor.media.video.entity.VideoStatus;
import uz.educentor.media.video.repository.VideoRepository;
import uz.educentor.media.video.service.VideoService;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class VideoServiceImpl implements VideoService {

    private final VideoRepository repository;
    private final GroupAccessGuard access;
    private final StoredObjects objects;
    private final UploadPolicy policy;
    private final ExternalVideoLink externalLinks;
    private final MediaProperties properties;
    private final Clock clock;

    public VideoServiceImpl(VideoRepository repository, GroupAccessGuard access, StoredObjects objects,
                            @Qualifier(MediaConfig.VIDEO_POLICY) UploadPolicy policy,
                            ExternalVideoLink externalLinks, MediaProperties properties, Clock clock) {
        this.repository = repository;
        this.access = access;
        this.objects = objects;
        this.policy = policy;
        this.externalLinks = externalLinks;
        this.properties = properties;
        this.clock = clock;
    }

    @Override
    @Transactional
    public VideoResponse upload(UUID groupId, String title, UUID lessonId, Integer durationSec, MultipartFile file) {
        AuthenticatedUser staff = access.assertStaff(groupId);
        if (file == null) {
            throw new BusinessException("Video file is required");
        }
        policy.violation(file.getSize(), file.getContentType()).ifPresent(reason -> {
            throw new BusinessException(reason);
        });
        Video video = newVideo(groupId, lessonId, durationSec, staff,
                StringUtils.hasText(title) ? title.trim() : StringUtils.cleanPath(
                        String.valueOf(file.getOriginalFilename())));
        video.setSource(VideoSource.UPLOAD);
        video.setContentType(UploadPolicy.normalize(file.getContentType()));
        video.setSizeBytes(file.getSize());
        video.setFileKey("videos/%s/%s".formatted(groupId, UUID.randomUUID()));
        objects.store(video.getFileKey(), file, video.getContentType());
        return toResponse(repository.save(video));
    }

    @Override
    @Transactional
    public VideoResponse addExternal(UUID groupId, ExternalVideoRequest request) {
        AuthenticatedUser staff = access.assertStaff(groupId);
        String url = externalLinks.normalize(request.url())
                .orElseThrow(() -> new BusinessException("Only https YouTube or Vimeo links are accepted"));
        Video video = newVideo(groupId, request.lessonId(), request.durationSec(), staff, request.title().trim());
        video.setSource(VideoSource.EXTERNAL_URL);
        video.setExternalUrl(url);
        return toResponse(repository.save(video));
    }

    @Override
    @Transactional(readOnly = true)
    public List<VideoResponse> list(UUID groupId) {
        access.assertViewer(groupId);
        return repository.findByGroupIdOrderByCreatedAtDesc(groupId).stream().map(VideoServiceImpl::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PlaybackLink playback(UUID videoId) {
        Video video = getViewable(videoId);
        if (video.getSource() == VideoSource.EXTERNAL_URL) {
            return new PlaybackLink(video.getId(), video.getSource(), video.getExternalUrl(), null,
                    video.getDurationSec());
        }
        Instant expiresAt = Instant.now(clock).plus(properties.streamUrlTtl());
        return new PlaybackLink(video.getId(), video.getSource(),
                objects.signedLink(video.getFileKey(), properties.streamUrlTtl()), expiresAt, video.getDurationSec());
    }

    @Override
    @Transactional(readOnly = true)
    public Video getViewable(UUID videoId) {
        Video video = getRequired(videoId);
        access.assertViewer(video.getGroupId());
        return video;
    }

    @Override
    @Transactional(readOnly = true)
    public Video getManaged(UUID videoId) {
        Video video = getRequired(videoId);
        access.assertStaff(video.getGroupId());
        return video;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Video> find(UUID videoId) {
        return repository.findById(videoId);
    }

    @Override
    @Transactional
    public void delete(UUID videoId) {
        Video video = getManaged(videoId);
        // Progress, minute views and buckets go with it (ON DELETE CASCADE).
        repository.delete(video);
        if (video.getFileKey() != null) {
            objects.removeAfterCommit(video.getFileKey());
        }
    }

    private Video getRequired(UUID id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Video", id));
    }

    private static Video newVideo(UUID groupId, UUID lessonId, Integer durationSec, AuthenticatedUser staff,
                                  String title) {
        if (durationSec != null && durationSec <= 0) {
            throw new BusinessException("Duration must be positive");
        }
        Video video = new Video();
        video.setGroupId(groupId);
        video.setLessonId(lessonId);
        video.setTitle(title);
        video.setDurationSec(durationSec);
        video.setStatus(VideoStatus.READY);
        video.setUploadedBy(staff.id());
        return video;
    }

    private static VideoResponse toResponse(Video v) {
        return new VideoResponse(v.getId(), v.getGroupId(), v.getLessonId(), v.getTitle(), v.getSource(),
                v.getContentType(), v.getSizeBytes(), v.getDurationSec(), v.getStatus(), v.getUploadedBy(),
                v.getCreatedAt());
    }
}
