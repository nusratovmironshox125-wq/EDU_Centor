package uz.educentor.media;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import uz.educentor.common.security.Role;
import uz.educentor.media.support.MediaIntegrationTest;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class VideoIntegrationTest extends MediaIntegrationTest {

    private UUID teacher;
    private UUID groupId;
    private UUID student;

    @BeforeEach
    void setUpGroup() {
        teacher = user(Role.TEACHER);
        groupId = group(teacher);
        student = user(Role.STUDENT);
        enroll(groupId, student, "ACTIVE");
    }

    @Test
    void uploadedVideo_streamUrlIsSignedFor10Minutes() throws Exception {
        UUID videoId = uploadVideo();

        mockMvc.perform(get("/api/v1/videos/{id}/stream-url", videoId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(student, Role.STUDENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.source").value("UPLOAD"))
                .andExpect(jsonPath("$.data.url").value(containsString("expires=600")))
                .andExpect(jsonPath("$.data.expiresAt").value(START.plus(Duration.ofMinutes(10)).toString()))
                .andExpect(jsonPath("$.data.resumePositionSec").value(0));
        mockMvc.perform(get("/api/v1/groups/{id}/videos", groupId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(student, Role.STUDENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(videoId.toString()));
    }

    @Test
    void externalLink_onlyHttpsYoutubeOrVimeo() throws Exception {
        UUID videoId = id(mockMvc.perform(postJson("/api/v1/groups/" + groupId + "/videos",
                        bearer(teacher, Role.TEACHER),
                        Map.of("title", "Intro", "url", "https://www.youtube.com/watch?v=dQw4w9WgXcQ")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.source").value("EXTERNAL_URL"))
                .andReturn());
        mockMvc.perform(get("/api/v1/videos/{id}/stream-url", videoId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(student, Role.STUDENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.url").value("https://www.youtube.com/watch?v=dQw4w9WgXcQ"))
                .andExpect(jsonPath("$.data.expiresAt").doesNotExist());

        mockMvc.perform(postJson("/api/v1/groups/" + groupId + "/videos", bearer(teacher, Role.TEACHER),
                        Map.of("title", "Bad", "url", "https://example.com/video.mp4")))
                .andExpect(status().isBadRequest());
        mockMvc.perform(postJson("/api/v1/groups/" + groupId + "/videos", bearer(teacher, Role.TEACHER),
                        Map.of("title", "Bad", "url", "http://vimeo.com/1")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void upload_wrongTypeIsRefused() throws Exception {
        mockMvc.perform(upload("/api/v1/groups/" + groupId + "/videos", bearer(teacher, Role.TEACHER),
                        new MockMultipartFile("file", "notes.pdf", "application/pdf", new byte[100]), Map.of()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Video file type application/pdf is not allowed"));
    }

    @Test
    void outsiders_get403() throws Exception {
        UUID videoId = uploadVideo();
        UUID outsider = user(Role.STUDENT);
        UUID otherTeacher = user(Role.TEACHER);

        mockMvc.perform(get("/api/v1/videos/{id}/stream-url", videoId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(outsider, Role.STUDENT)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/groups/{id}/videos", groupId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(outsider, Role.STUDENT)))
                .andExpect(status().isForbidden());
        mockMvc.perform(putJson("/api/v1/videos/" + videoId + "/progress", bearer(outsider, Role.STUDENT),
                        Map.of("positionSec", 10, "durationSec", 600)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/videos/{id}/analytics", videoId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(otherTeacher, Role.TEACHER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/videos/{id}/analytics", videoId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(student, Role.STUDENT)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/videos/{id}", videoId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(otherTeacher, Role.TEACHER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void delete_byTeacher() throws Exception {
        UUID videoId = uploadVideo();
        mockMvc.perform(delete("/api/v1/videos/{id}", videoId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacher, Role.TEACHER)))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/videos/{id}/stream-url", videoId)
                        .header(HttpHeaders.AUTHORIZATION, bearer(student, Role.STUDENT)))
                .andExpect(status().isNotFound());
    }

    private UUID uploadVideo() throws Exception {
        return id(mockMvc.perform(upload("/api/v1/groups/" + groupId + "/videos", bearer(teacher, Role.TEACHER),
                        new MockMultipartFile("file", "lesson.mp4", "video/mp4", new byte[2048]),
                        Map.of("title", "Lesson video", "durationSec", "600")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.durationSec").value(600))
                .andReturn());
    }
}
