package uz.educentor.academic;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import uz.educentor.academic.group.repository.GroupRepository;
import uz.educentor.academic.messaging.AcademicEventPublisher;
import uz.educentor.academic.support.AcademicTestSupport;
import uz.educentor.common.messaging.OutboxEvent;
import uz.educentor.common.messaging.OutboxEventRepository;
import uz.educentor.common.replica.UserProfileRepository;
import uz.educentor.common.security.JwtTokenService;
import uz.educentor.common.security.Role;
import uz.educentor.common.test.ServiceIntegrationTest;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ServiceIntegrationTest
@AutoConfigureMockMvc
class AcademicFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserProfileRepository profiles;
    @Autowired
    private JwtTokenService tokens;
    @Autowired
    private GroupRepository groups;
    @Autowired
    private OutboxEventRepository outbox;

    private AcademicTestSupport support;
    private String admin;

    @BeforeEach
    void setUp() {
        support = new AcademicTestSupport(mockMvc, objectMapper, profiles, tokens);
        admin = support.adminBearer();
    }

    @Test
    void createCourse_weightsNotHundred_returns400() throws Exception {
        UUID subjectId = support.createSubject(admin);

        mockMvc.perform(support.postJson("/api/v1/courses", admin, Map.of(
                        "subjectId", subjectId, "name", "Bad weights",
                        "gradingSchemeId", AcademicTestSupport.POINTS_100_SCHEME,
                        "weights", Map.of("ASSIGNMENT", 50, "EXAM", 40),
                        "monthlyPrice", "100000.00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("100")));
    }

    @Test
    void createGroup_byTeacher_returns403() throws Exception {
        UUID teacher = support.user(Role.TEACHER);
        UUID courseId = support.createCourse(admin);

        mockMvc.perform(support.postJson("/api/v1/groups", support.bearer(teacher, Role.TEACHER), Map.of(
                        "courseId", courseId, "teacherId", teacher, "name", "X", "capacity", 5, "status", "ACTIVE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void createGroup_teacherNotInReplica_returns400() throws Exception {
        UUID courseId = support.createCourse(admin);

        mockMvc.perform(support.postJson("/api/v1/groups", admin, Map.of(
                        "courseId", courseId, "teacherId", UUID.randomUUID(), "name", "X", "capacity", 5,
                        "status", "ACTIVE")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void schedule_replaceAndValidate() throws Exception {
        UUID groupId = support.createGroup(admin, support.createCourse(admin), support.user(Role.TEACHER), 10);

        mockMvc.perform(support.putJson("/api/v1/groups/" + groupId + "/schedule", admin, Map.of("slots", List.of(
                        Map.of("weekday", "MONDAY", "startTime", "14:00", "endTime", "15:30"),
                        Map.of("weekday", "WEDNESDAY", "startTime", "14:00", "endTime", "15:30")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.schedule", hasSize(2)));

        mockMvc.perform(support.putJson("/api/v1/groups/" + groupId + "/schedule", admin, Map.of("slots", List.of(
                        Map.of("weekday", "FRIDAY", "startTime", "16:00", "endTime", "15:00")))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void enrollment_duplicateFreezeAndLeave_keepSeatCountRight() throws Exception {
        UUID groupId = support.createGroup(admin, support.createCourse(admin), support.user(Role.TEACHER), 2);
        UUID student = support.user(Role.STUDENT);
        support.enroll(admin, groupId, student);

        mockMvc.perform(support.postJson("/api/v1/groups/" + groupId + "/enrollments", admin,
                        Map.of("studentId", student)))
                .andExpect(status().isConflict());
        mockMvc.perform(support.postJson("/api/v1/groups/" + groupId + "/enrollments", admin,
                        Map.of("studentId", support.user(Role.TEACHER))))
                .andExpect(status().isBadRequest());

        String enrollmentId = support.data(mockMvc.perform(get("/api/v1/groups/" + groupId + "/students")
                        .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk()).andReturn()).get(0).get("enrollmentId").asText();
        mockMvc.perform(patch("/api/v1/enrollments/" + enrollmentId + "/status")
                        .header(HttpHeaders.AUTHORIZATION, admin).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"FROZEN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FROZEN"));
        assertThat(groups.currentEnrolledCount(groupId)).isZero();

        support.enroll(admin, groupId, student);
        assertThat(groups.currentEnrolledCount(groupId)).isEqualTo(1);

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/api/v1/groups/" + groupId + "/enrollments/" + student)
                        .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("LEFT"))
                .andExpect(jsonPath("$.data.leftAt").isNotEmpty());
        assertThat(groups.currentEnrolledCount(groupId)).isZero();
    }

    @Test
    void attendance_bulkMarkRemarkAndStudentSummary() throws Exception {
        UUID teacher = support.user(Role.TEACHER);
        String teacherBearer = support.bearer(teacher, Role.TEACHER);
        UUID groupId = support.createGroup(admin, support.createCourse(admin), teacher, 10);
        UUID ali = support.user(Role.STUDENT);
        UUID vali = support.user(Role.STUDENT);
        UUID gani = support.user(Role.STUDENT);
        for (UUID student : List.of(ali, vali, gani)) {
            support.enroll(admin, groupId, student);
        }
        UUID lesson1 = support.createLesson(teacherBearer, groupId, "2026-09-01");
        UUID lesson2 = support.createLesson(teacherBearer, groupId, "2026-09-03");

        mockMvc.perform(support.putJson("/api/v1/lessons/" + lesson1 + "/attendance", teacherBearer,
                        Map.of("entries", List.of(
                                Map.of("studentId", ali, "status", "PRESENT"),
                                Map.of("studentId", vali, "status", "LATE"),
                                Map.of("studentId", gani, "status", "ABSENT")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(3)));
        // re-marking updates the existing row instead of adding a second one
        mockMvc.perform(support.putJson("/api/v1/lessons/" + lesson1 + "/attendance", teacherBearer,
                        Map.of("entries", List.of(Map.of("studentId", gani, "status", "PRESENT")))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(3)));
        mockMvc.perform(support.putJson("/api/v1/lessons/" + lesson2 + "/attendance", teacherBearer,
                        Map.of("entries", List.of(Map.of("studentId", vali, "status", "ABSENT")))))
                .andExpect(status().isOk());

        // vali: LATE + ABSENT -> (0 + 0.5) / 2 = 25 %
        mockMvc.perform(get("/api/v1/students/" + vali + "/attendance")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(vali, Role.STUDENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.summary.total").value(2))
                .andExpect(jsonPath("$.data.summary.percent").value(25.0))
                .andExpect(jsonPath("$.data.records", hasSize(2)));

        long attendanceEvents = outbox.findAll().stream().map(OutboxEvent::getEventType)
                .filter(AcademicEventPublisher.ATTENDANCE_MARKED::equals).count();
        assertThat(attendanceEvents).isGreaterThanOrEqualTo(5);
    }

    @Test
    void attendance_studentNotInGroup_returns400() throws Exception {
        UUID teacher = support.user(Role.TEACHER);
        String teacherBearer = support.bearer(teacher, Role.TEACHER);
        UUID groupId = support.createGroup(admin, support.createCourse(admin), teacher, 10);
        UUID lesson = support.createLesson(teacherBearer, groupId, "2026-09-01");

        mockMvc.perform(support.putJson("/api/v1/lessons/" + lesson + "/attendance", teacherBearer,
                        Map.of("entries", List.of(Map.of("studentId", support.user(Role.STUDENT),
                                "status", "PRESENT")))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void ownership_otherTeacherAndOtherStudent_get403() throws Exception {
        UUID teacher = support.user(Role.TEACHER);
        UUID otherTeacher = support.user(Role.TEACHER);
        UUID groupId = support.createGroup(admin, support.createCourse(admin), teacher, 10);
        UUID student = support.user(Role.STUDENT);
        support.enroll(admin, groupId, student);
        String other = support.bearer(otherTeacher, Role.TEACHER);

        mockMvc.perform(get("/api/v1/groups/" + groupId).header(HttpHeaders.AUTHORIZATION, other))
                .andExpect(status().isForbidden());
        mockMvc.perform(support.postJson("/api/v1/groups/" + groupId + "/lessons", other,
                        Map.of("lessonDate", "2026-09-01", "topic", "Hack")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/students/" + student + "/attendance")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(support.user(Role.STUDENT), Role.STUDENT)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/students/" + student + "/attendance")
                        .header(HttpHeaders.AUTHORIZATION, other))
                .andExpect(status().isForbidden());

        // own teacher and the linked parent may look
        mockMvc.perform(get("/api/v1/students/" + student + "/attendance")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(teacher, Role.TEACHER)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/students/" + student + "/attendance")
                        .header(HttpHeaders.AUTHORIZATION,
                                support.bearer(UUID.randomUUID(), Role.PARENT, Set.of(student))))
                .andExpect(status().isOk());
    }

    @Test
    void groupList_teacherSeesOnlyOwnGroups_andPaginates() throws Exception {
        UUID teacher = support.user(Role.TEACHER);
        UUID courseId = support.createCourse(admin);
        support.createGroup(admin, courseId, teacher, 10);
        support.createGroup(admin, courseId, teacher, 10);
        UUID otherTeacher = support.user(Role.TEACHER);
        support.createGroup(admin, courseId, otherTeacher, 10);

        mockMvc.perform(get("/api/v1/groups").param("teacherId", otherTeacher.toString())
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(teacher, Role.TEACHER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2));

        JsonNode page = support.data(mockMvc.perform(get("/api/v1/groups")
                        .param("courseId", courseId.toString()).param("size", "2").param("page", "1")
                        .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk()).andReturn());
        assertThat(page.get("totalElements").asLong()).isEqualTo(3);
        assertThat(page.get("content")).hasSize(1);
        assertThat(page.get("last").asBoolean()).isTrue();
    }

    @Test
    void groupCreated_writesOutboxEventWithCoursePrice() throws Exception {
        UUID groupId = support.createGroup(admin, support.createCourse(admin), support.user(Role.TEACHER), 10);

        OutboxEvent event = outbox.findAll().stream()
                .filter(e -> e.getEventType().equals(AcademicEventPublisher.GROUP_CREATED))
                .filter(e -> e.getMessageKey().equals(groupId.toString()))
                .findFirst().orElseThrow();
        JsonNode payload = objectMapper.readTree(event.getEnvelope()).get("payload");
        assertThat(payload.get("monthlyPrice").decimalValue()).isEqualByComparingTo("500000.00");
        assertThat(payload.get("gradingSchemeCode").asText()).isEqualTo("POINTS_100");
        assertThat(payload.get("weights").get("EXAM").asInt()).isEqualTo(40);
    }
}
