package uz.educentor.media.progress.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import uz.educentor.common.groupreplica.GroupDirectory;
import uz.educentor.common.replica.UserDirectory;
import uz.educentor.common.replica.UserProfile;
import uz.educentor.common.security.AuthenticatedUser;
import uz.educentor.common.security.CurrentUserProvider;
import uz.educentor.common.security.Role;
import uz.educentor.media.config.MediaProperties;
import uz.educentor.media.domain.WatchProgress;
import uz.educentor.media.messaging.MediaEventPublisher;
import uz.educentor.media.progress.buffer.ProgressBuffer;
import uz.educentor.media.progress.buffer.ProgressKey;
import uz.educentor.media.progress.buffer.ProgressSnapshot;
import uz.educentor.media.progress.dto.ProgressRequest;
import uz.educentor.media.progress.dto.ProgressResponse;
import uz.educentor.media.progress.dto.StreamUrlResponse;
import uz.educentor.media.progress.dto.StudentProgressRow;
import uz.educentor.media.progress.dto.VideoAnalyticsResponse;
import uz.educentor.media.progress.entity.VideoProgress;
import uz.educentor.media.progress.repository.VideoProgressRepository;
import uz.educentor.media.progress.repository.WatchBucketRepository;
import uz.educentor.media.progress.service.ProgressService;
import uz.educentor.media.video.dto.PlaybackLink;
import uz.educentor.media.video.entity.Video;
import uz.educentor.media.video.service.VideoService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProgressServiceImpl implements ProgressService {

    private static final int FLUSH_BATCH = 500;
    /** Upper bound per run, so one run can not go on forever while reports keep coming. */
    private static final int MAX_BATCHES_PER_RUN = 20;

    private final VideoService videos;
    private final VideoProgressRepository progressRepository;
    private final WatchBucketRepository buckets;
    private final ProgressBuffer buffer;
    private final GroupDirectory groups;
    private final UserDirectory users;
    private final CurrentUserProvider currentUser;
    private final MediaEventPublisher events;
    private final WatchProgress watch;
    private final MediaProperties properties;
    private final TransactionTemplate transactions;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public StreamUrlResponse streamUrl(UUID videoId) {
        PlaybackLink link = videos.playback(videoId);
        AuthenticatedUser user = currentUser.current();
        int resume = user.hasRole(Role.STUDENT) ? resumePosition(new ProgressKey(videoId, user.id())) : 0;
        return new StreamUrlResponse(link.videoId(), link.source(), link.url(), link.expiresAt(), link.durationSec(),
                resume);
    }

    @Override
    @Transactional(readOnly = true)
    public ProgressResponse record(UUID videoId, ProgressRequest request) {
        Video video = videos.getViewable(videoId);
        AuthenticatedUser student = currentUser.current();
        if (!student.hasRole(Role.STUDENT) || !groups.isActiveStudent(video.getGroupId(), student.id())) {
            throw new AccessDeniedException("Only active students of the group report progress");
        }
        Integer duration = video.getDurationSec() != null ? video.getDurationSec() : request.durationSec();
        int position = watch.clamp(request.positionSec(), duration);
        ProgressKey key = new ProgressKey(videoId, student.id());
        Instant now = Instant.now(clock).truncatedTo(ChronoUnit.MILLIS);
        buffer.record(key, position, duration == null ? 0 : duration, now);

        Optional<VideoProgress> stored = progressRepository.findByVideoIdAndStudentId(videoId, student.id());
        int furthest = buffer.snapshot(key).map(ProgressSnapshot::furthestPositionSec).orElse(position);
        BigDecimal percent = watch.percent(furthest, duration);
        if (stored.isPresent() && stored.get().getMaxWatchedPercent().compareTo(percent) > 0) {
            percent = stored.get().getMaxWatchedPercent();
        }
        boolean completed = stored.map(VideoProgress::isCompleted).orElse(false) || watch.isCompleted(percent);
        return new ProgressResponse(videoId, position, percent, completed);
    }

    @Override
    public int flush() {
        int written = 0;
        Map<ProgressKey, Set<Integer>> failed = new LinkedHashMap<>();
        for (int batch = 0; batch < MAX_BATCHES_PER_RUN; batch++) {
            List<ProgressKey> keys = buffer.takeDirty(FLUSH_BATCH);
            for (ProgressKey key : keys) {
                Set<Integer> minutes = buffer.takeMinutes(key);
                try {
                    Boolean done = transactions.execute(status -> flushOne(key, minutes));
                    if (Boolean.TRUE.equals(done)) {
                        written++;
                    }
                } catch (RuntimeException ex) {
                    log.warn("Progress flush failed for {}, will retry", key, ex);
                    failed.put(key, minutes);
                }
            }
            if (keys.size() < FLUSH_BATCH) {
                break;
            }
        }
        failed.forEach(buffer::restore);
        return written;
    }

    @Override
    @Transactional(readOnly = true)
    public VideoAnalyticsResponse analytics(UUID videoId) {
        Video video = videos.getManaged(videoId);
        Map<UUID, VideoProgress> progressByStudent = progressRepository.findByVideoId(videoId).stream()
                .collect(Collectors.toMap(VideoProgress::getStudentId, Function.identity()));
        List<UUID> active = groups.activeStudentIds(video.getGroupId());
        Set<UUID> studentIds = new LinkedHashSet<>(active);
        studentIds.addAll(progressByStudent.keySet());
        Map<UUID, UserProfile> profiles = users.findAll(studentIds);

        List<StudentProgressRow> rows = new ArrayList<>();
        for (UUID studentId : studentIds) {
            VideoProgress p = progressByStudent.get(studentId);
            UserProfile profile = profiles.get(studentId);
            String name = profile == null ? null : profile.getFullName();
            rows.add(p == null
                    ? new StudentProgressRow(studentId, name, 0, BigDecimal.ZERO.setScale(2), false, null)
                    : new StudentProgressRow(studentId, name, p.getLastPositionSec(), p.getMaxWatchedPercent(),
                    p.isCompleted(), p.getLastWatchedAt()));
        }
        int completed = (int) progressByStudent.values().stream().filter(VideoProgress::isCompleted).count();
        BigDecimal average = progressByStudent.isEmpty() ? BigDecimal.ZERO.setScale(2)
                : progressByStudent.values().stream().map(VideoProgress::getMaxWatchedPercent)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(progressByStudent.size()), 2, RoundingMode.HALF_UP);
        return new VideoAnalyticsResponse(video.getId(), video.getTitle(), video.getDurationSec(), active.size(),
                progressByStudent.size(), completed, average, buckets.buckets(videoId), rows);
    }

    private boolean flushOne(ProgressKey key, Set<Integer> minutes) {
        Optional<ProgressSnapshot> buffered = buffer.snapshot(key);
        Optional<Video> found = videos.find(key.videoId());
        if (buffered.isEmpty() || found.isEmpty()) {
            return false;
        }
        ProgressSnapshot snapshot = buffered.get();
        Video video = found.get();
        VideoProgress progress = progressRepository.findByVideoIdAndStudentId(key.videoId(), key.studentId())
                .orElseGet(() -> newProgress(key));
        Integer duration = video.getDurationSec() != null ? video.getDurationSec()
                : snapshot.durationSec() > 0 ? Integer.valueOf(snapshot.durationSec()) : progress.getDurationSec();

        progress.setLastPositionSec(snapshot.positionSec());
        progress.setDurationSec(duration);
        if (progress.getLastWatchedAt() == null || snapshot.watchedAt().isAfter(progress.getLastWatchedAt())) {
            progress.setLastWatchedAt(snapshot.watchedAt());
        }
        BigDecimal percent = watch.percent(snapshot.furthestPositionSec(), duration);
        if (percent.compareTo(progress.getMaxWatchedPercent()) > 0) {
            progress.setMaxWatchedPercent(percent);
        }
        boolean newlyCompleted = !progress.isCompleted() && watch.isCompleted(progress.getMaxWatchedPercent());
        if (newlyCompleted) {
            progress.setCompleted(true);
            progress.setCompletedAt(snapshot.watchedAt());
        }
        LocalDate day = LocalDate.ofInstant(snapshot.watchedAt(), properties.zone());
        boolean firstToday = !day.equals(progress.getLastEventDate());
        if (firstToday) {
            progress.setLastEventDate(day);
        }
        VideoProgress saved = progressRepository.save(progress);

        if (firstToday) {
            events.videoWatched(saved.getId(), video.getId(), video.getGroupId(), key.studentId(),
                    snapshot.watchedAt(), snapshot.positionSec(), saved.getMaxWatchedPercent());
        }
        if (newlyCompleted) {
            events.videoCompleted(saved.getId(), video.getId(), video.getGroupId(), key.studentId(),
                    saved.getCompletedAt());
        }
        minutes.forEach(minute -> buckets.countViewer(key.videoId(), key.studentId(), minute));
        return true;
    }

    private int resumePosition(ProgressKey key) {
        return buffer.snapshot(key).map(ProgressSnapshot::positionSec)
                .or(() -> progressRepository.findByVideoIdAndStudentId(key.videoId(), key.studentId())
                        .map(VideoProgress::getLastPositionSec))
                .orElse(0);
    }

    private static VideoProgress newProgress(ProgressKey key) {
        VideoProgress progress = new VideoProgress();
        progress.setVideoId(key.videoId());
        progress.setStudentId(key.studentId());
        return progress;
    }
}
