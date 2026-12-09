package uz.educentor.academic.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import uz.educentor.common.replica.UserProfile;
import uz.educentor.common.replica.UserProfileRepository;
import uz.educentor.common.security.AuthenticatedUser;
import uz.educentor.common.security.JwtTokenService;
import uz.educentor.common.security.Role;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Seeds the user replica directly and drives the academic API with real JWTs.
 */
public final class AcademicTestSupport {

    /** Seeded by V3: the 100-point scheme. */
    public static final String POINTS_100_SCHEME = "00000000-0000-0000-0000-000000000001";

    private final MockMvc mockMvc;
    private final ObjectMapper objectMapper;
    private final UserProfileRepository profiles;
    private final JwtTokenService tokens;

    public AcademicTestSupport(MockMvc mockMvc, ObjectMapper objectMapper, UserProfileRepository profiles,
                               JwtTokenService tokens) {
        this.mockMvc = mockMvc;
        this.objectMapper = objectMapper;
        this.profiles = profiles;
        this.tokens = tokens;
    }

    public UUID user(Role role) {
        UUID id = UUID.randomUUID();
        UserProfile profile = new UserProfile(id);
        profile.setFullName(role.name().toLowerCase() + " " + id.toString().substring(0, 8));
        profile.setRole(role);
        profile.setActive(true);
        profile.setUpdatedAt(Instant.now());
        profiles.saveAndFlush(profile);
        return id;
    }

    public String bearer(UUID userId, Role role) {
        return bearer(userId, role, Set.of());
    }

    public String bearer(UUID userId, Role role, Set<UUID> children) {
        return "Bearer " + tokens.issueAccessToken(new AuthenticatedUser(userId, role, children));
    }

    public String adminBearer() {
        return bearer(UUID.randomUUID(), Role.ADMIN);
    }

    public MockHttpServletRequestBuilder postJson(String url, String bearer, Object body) throws Exception {
        return post(url).header(HttpHeaders.AUTHORIZATION, bearer).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }

    public MockHttpServletRequestBuilder putJson(String url, String bearer, Object body) throws Exception {
        return put(url).header(HttpHeaders.AUTHORIZATION, bearer).contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body));
    }

    public JsonNode data(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("data");
    }

    public UUID createSubject(String admin) throws Exception {
        MvcResult result = mockMvc.perform(postJson("/api/v1/subjects", admin,
                        Map.of("name", "Subject " + UUID.randomUUID(), "description", "test")))
                .andExpect(status().isCreated()).andReturn();
        return UUID.fromString(data(result).get("id").asText());
    }

    public UUID createCourse(String admin) throws Exception {
        UUID subjectId = createSubject(admin);
        MvcResult result = mockMvc.perform(postJson("/api/v1/courses", admin, Map.of(
                        "subjectId", subjectId,
                        "name", "Course " + UUID.randomUUID(),
                        "gradingSchemeId", POINTS_100_SCHEME,
                        "weights", Map.of("ASSIGNMENT", 40, "EXAM", 40, "QUIZ", 20),
                        "monthlyPrice", "500000.00")))
                .andExpect(status().isCreated()).andReturn();
        return UUID.fromString(data(result).get("id").asText());
    }

    public UUID createGroup(String admin, UUID courseId, UUID teacherId, int capacity) throws Exception {
        MvcResult result = mockMvc.perform(postJson("/api/v1/groups", admin, Map.of(
                        "courseId", courseId,
                        "teacherId", teacherId,
                        "name", "Group " + UUID.randomUUID().toString().substring(0, 8),
                        "room", "101",
                        "capacity", capacity,
                        "status", "ACTIVE")))
                .andExpect(status().isCreated()).andReturn();
        return UUID.fromString(data(result).get("id").asText());
    }

    public void enroll(String admin, UUID groupId, UUID studentId) throws Exception {
        mockMvc.perform(postJson("/api/v1/groups/" + groupId + "/enrollments", admin,
                        Map.of("studentId", studentId)))
                .andExpect(status().isCreated());
    }

    public UUID createLesson(String bearer, UUID groupId, String date) throws Exception {
        MvcResult result = mockMvc.perform(postJson("/api/v1/groups/" + groupId + "/lessons", bearer,
                        Map.of("lessonDate", date, "topic", "Topic " + date)))
                .andExpect(status().isCreated()).andReturn();
        return UUID.fromString(data(result).get("id").asText());
    }
}
