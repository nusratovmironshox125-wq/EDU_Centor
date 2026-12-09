package uz.educentor.media;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import uz.educentor.common.messaging.OutboxEvent;
import uz.educentor.common.messaging.OutboxEventRepository;
import uz.educentor.common.security.Role;
import uz.educentor.media.messaging.MediaEventPublisher;
import uz.educentor.media.progress.entity.VideoProgress;
import uz.educentor.media.progress.repository.VideoProgressRepository;
import uz.educentor.media.progress.service.ProgressService;
import uz.educentor.media.support.MediaIntegrationTest;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * BR-11: reports go to Redis, the minute flush writes them, 90% completes, events and minute buckets.
 */
class VideoProgressIntegrationTest extends MediaIntegrationTest {

    @Autowired
    private ProgressService progressService;
    @Autowired
    private VideoProgressRepository progress;
    @Autowired
    private OutboxEventRepository outbox;
    @Autowired
    private StringRedisTemplate redis;

    private UUID teacher;
    private UUID groupId;
    private UUID student;
    private UUID videoId;

    @BeforeEach
    void setUpVideo() throws Exception {
        teacher = user(Role.TEACHER);
        groupId = group(teacher);
        student = user(Role.STUDENT);
        enroll(groupId, student, "ACTIVE");
        // 100 seconds long: 90% is position 90.
        videoId = id(mockMvc.perform(upload("/api/v1/groups/" + groupId + "/videos", bearer(teacher, Role.TEACHER),
                        new MockMultipartFile("file", "v.mp4", "video/mp4", new byte[512]),
                        Map.of("title", "Short", "durationSec", "100")))
                .andExpect(status().isCreated()).andReturn());
    }

    @Test
    void resumePosition_comesBackFromBufferAndAfterFlushFromDatabase() throws Exception {
        report(student, 40);
        report(student, 75);
        assertThat(resume(student)).isEqualTo(75);

        progressService.flush();
        VideoProgress stored = progress.findByVideoIdAndStudentId(videoId, student).orElseThrow();
        assertThat(stored.getLastPositionSec()).isEqualTo(75);
        assertThat(stored.getMaxWatchedPercent()).isEqualByComparingTo("75.00");

        // Buffer gone (Redis restarted): the stored position is used.
        redis.delete("media:progress:" + videoId + ":" + student);
        assertThat(resume(student)).isEqualTo(75);

        // Going back keeps the furthest share but resumes at the new position.
        report(student, 20);
        progressService.flush();
        assertThat(resume(student)).isEqualTo(20);
        stored = progress.findByVideoIdAndStudentId(videoId, student).orElseThrow();
        assertThat(stored.getLastPositionSec()).isEqualTo(20);
        assertThat(stored.getMaxWatchedPercent()).isEqualByComparingTo("75.00");
    }

    @Test
    void completed_from90Percent_onceWithOneEvent() throws Exception {
        JsonNode at89 = report(student, 89);
        assertThat(at89.get("completed").asBoolean()).isFalse();
        progressService.flush();
        assertThat(progress.findByVideoIdAndStudentId(videoId, student).orElseThrow().isCompleted()).isFalse();
        assertThat(events(MediaEventPublisher.VIDEO_COMPLETED)).isZero();

        JsonNode at90 = report(student, 90);
        assertThat(at90.get("completed").asBoolean()).isTrue();
        assertThat(at90.get("watchedPercent").decimalValue()).isEqualByComparingTo("90.00");
        progressService.flush();
        VideoProgress stored = progress.findByVideoIdAndStudentId(videoId, student).orElseThrow();
        assertThat(stored.isCompleted()).isTrue();
        assertThat(stored.getCompletedAt()).isEqualTo(START);

        report(student, 100);
        progressService.flush();
        assertThat(events(MediaEventPublisher.VIDEO_COMPLETED)).isEqualTo(1);
    }

    @Test
    void videoWatched_atMostOncePerDay() throws Exception {
        report(student, 10);
        progressService.flush();
        clock.set(START.plus(Duration.ofHours(2)));
        report(student, 20);
        progressService.flush();
        assertThat(events(MediaEventPublisher.VIDEO_WATCHED)).isEqualTo(1);

        clock.set(START.plus(Duration.ofDays(1)));
        report(student, 30);
        progressService.flush();
        assertThat(events(MediaEventPublisher.VIDEO_WATCHED)).isEqualTo(2);
    }

    @Test
    void analytics_countsEachStudentOncePerMinute() throws Exception {
        UUID second = user(Role.STUDENT);
        UUID idle = user(Role.STUDENT);
        enroll(groupId, second, "ACTIVE");
        enroll(groupId, idle, "ACTIVE");
        // First student: minute 0 and minute 1, then rewatches minute 0. Second student: minute 0 only.
        report(student, 30);
        report(student, 70);
        progressService.flush();
        report(student, 10);
        report(second, 20);
        progressService.flush();
        report(student, 95);
        progressService.flush();

        mockMvc.perform(get("/api/v1/videos/{id}/analytics", videoId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacher, Role.TEACHER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.studentsInGroup").value(3))
                .andExpect(jsonPath("$.data.viewers").value(2))
                .andExpect(jsonPath("$.data.completedCount").value(1))
                .andExpect(jsonPath("$.data.buckets[0].minute").value(0))
                .andExpect(jsonPath("$.data.buckets[0].viewers").value(2))
                .andExpect(jsonPath("$.data.buckets[1].minute").value(1))
                .andExpect(jsonPath("$.data.buckets[1].viewers").value(1))
                .andExpect(jsonPath("$.data.students.length()").value(3));
    }

    @Test
    void progress_onlyFromActiveStudents() throws Exception {
        mockMvc.perform(putJson("/api/v1/videos/" + videoId + "/progress", bearer(teacher, Role.TEACHER),
                        Map.of("positionSec", 10, "durationSec", 100)))
                .andExpect(status().isForbidden());
        UUID frozen = user(Role.STUDENT);
        enroll(groupId, frozen, "FROZEN");
        mockMvc.perform(putJson("/api/v1/videos/" + videoId + "/progress", bearer(frozen, Role.STUDENT),
                        Map.of("positionSec", 10, "durationSec", 100)))
                .andExpect(status().isForbidden());
        mockMvc.perform(putJson("/api/v1/videos/" + videoId + "/progress", bearer(student, Role.STUDENT),
                        Map.of("positionSec", -1)))
                .andExpect(status().isBadRequest());
    }

    private JsonNode report(UUID who, int positionSec) throws Exception {
        return data(mockMvc.perform(putJson("/api/v1/videos/" + videoId + "/progress", bearer(who, Role.STUDENT),
                        Map.of("positionSec", positionSec, "durationSec", 100)))
                .andExpect(status().isOk()).andReturn());
    }

    private int resume(UUID who) throws Exception {
        return data(mockMvc.perform(get("/api/v1/videos/{id}/stream-url", videoId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(who, Role.STUDENT)))
                .andExpect(status().isOk()).andReturn()).get("resumePositionSec").asInt();
    }

    private long events(String type) {
        return outbox.findAll().stream()
                .filter(e -> e.getEventType().equals(type) && e.getMessageKey().equals(student.toString()))
                .map(OutboxEvent::getEnvelope)
                .filter(envelope -> envelope.contains(videoId.toString()))
                .count();
    }
}
