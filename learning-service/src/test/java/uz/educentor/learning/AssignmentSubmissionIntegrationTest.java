package uz.educentor.learning;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import uz.educentor.common.messaging.OutboxEvent;
import uz.educentor.common.messaging.OutboxEventRepository;
import uz.educentor.common.security.Role;
import uz.educentor.learning.messaging.LearningEventPublisher;
import uz.educentor.learning.support.LearningIntegrationTest;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AssignmentSubmissionIntegrationTest extends LearningIntegrationTest {

    @Autowired
    private OutboxEventRepository outbox;

    private UUID teacher;
    private String teacherBearer;
    private UUID groupId;
    private UUID student;
    private String studentBearer;

    @BeforeEach
    void setUp() {
        teacher = support.user(Role.TEACHER);
        teacherBearer = support.bearer(teacher, Role.TEACHER);
        groupId = support.group(teacher);
        student = support.user(Role.STUDENT);
        studentBearer = support.bearer(student, Role.STUDENT);
        support.enroll(groupId, student, "ACTIVE");
    }

    @Test
    void fileAssignment_resubmitGradeRegrade_keepsVersionsAndHistory() throws Exception {
        UUID assignmentId = createAssignment("FILE", Instant.now().plus(1, ChronoUnit.DAYS));

        mockMvc.perform(fileSubmission(assignmentId, "v1", "application/pdf"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.version").value(1))
                .andExpect(jsonPath("$.data.late").value(false));
        String submissionId = support.data(mockMvc.perform(fileSubmission(assignmentId, "v2", "application/pdf"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.version").value(2))
                .andReturn()).get("id").asText();

        // teacher sees only the latest version
        mockMvc.perform(get("/api/v1/assignments/" + assignmentId + "/submissions")
                        .header(HttpHeaders.AUTHORIZATION, teacherBearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].version").value(2));

        mockMvc.perform(get("/api/v1/submissions/" + submissionId + "/file")
                        .header(HttpHeaders.AUTHORIZATION, studentBearer))
                .andExpect(status().isOk())
                .andExpect(content().bytes("v2".getBytes()));
        mockMvc.perform(get("/api/v1/submissions/" + submissionId + "/file")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(support.user(Role.STUDENT), Role.STUDENT)))
                .andExpect(status().isForbidden());

        mockMvc.perform(support.putJson("/api/v1/submissions/" + submissionId + "/grade", teacherBearer,
                        Map.of("score", 25)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(support.putJson("/api/v1/submissions/" + submissionId + "/grade", teacherBearer,
                        Map.of("score", 15)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.gradePercent").value(75.0));
        mockMvc.perform(support.putJson("/api/v1/submissions/" + submissionId + "/grade", teacherBearer,
                        Map.of("score", 17)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.gradePercent").value(85.0));

        // the student sees every own version with the grade
        mockMvc.perform(get("/api/v1/assignments/" + assignmentId + "/submissions/mine")
                        .header(HttpHeaders.AUTHORIZATION, studentBearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andExpect(jsonPath("$.data[0].version").value(1))
                .andExpect(jsonPath("$.data[1].gradePercent").value(85.0));
        mockMvc.perform(get("/api/v1/assignments/" + assignmentId + "/submissions/mine")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(support.user(Role.STUDENT), Role.STUDENT)))
                .andExpect(status().isForbidden());

        JsonNode grades = support.data(mockMvc.perform(get("/api/v1/students/" + student + "/grades")
                        .header(HttpHeaders.AUTHORIZATION, studentBearer))
                .andExpect(status().isOk()).andReturn());
        assertThat(grades.get("groups")).hasSize(1);
        JsonNode grade = grades.get("groups").get(0).get("grades").get(0);
        assertThat(grade.get("valuePercent").decimalValue()).isEqualByComparingTo("85");

        mockMvc.perform(get("/api/v1/grades/" + grade.get("id").asText() + "/history")
                        .header(HttpHeaders.AUTHORIZATION, teacherBearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andExpect(jsonPath("$.data[0].oldValue").doesNotExist())
                .andExpect(jsonPath("$.data[1].oldValue").value(75.0))
                .andExpect(jsonPath("$.data[1].newValue").value(85.0));

        long gradeEvents = outbox.findAll().stream().map(OutboxEvent::getEventType)
                .filter(LearningEventPublisher.GRADE_ASSIGNED::equals).count();
        assertThat(gradeEvents).isGreaterThanOrEqualTo(2);
        long submissionEvents = outbox.findAll().stream()
                .filter(event -> event.getEventType().equals(LearningEventPublisher.SUBMISSION_CREATED)
                        && event.getMessageKey().equals(student.toString()))
                .count();
        assertThat(submissionEvents).isEqualTo(2);

        // an assignment with submissions can not be deleted
        mockMvc.perform(delete("/api/v1/assignments/" + assignmentId).header(HttpHeaders.AUTHORIZATION, teacherBearer))
                .andExpect(status().isConflict());
    }

    @Test
    void submission_afterDeadline_isMarkedLate_andFilterable() throws Exception {
        UUID assignmentId = createAssignment("TEXT", Instant.now().minus(1, ChronoUnit.HOURS));

        mockMvc.perform(multipart("/api/v1/assignments/" + assignmentId + "/submissions")
                        .param("text", "My essay").header(HttpHeaders.AUTHORIZATION, studentBearer))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.late").value(true));

        mockMvc.perform(get("/api/v1/assignments/" + assignmentId + "/submissions").param("late", "true")
                        .header(HttpHeaders.AUTHORIZATION, teacherBearer))
                .andExpect(jsonPath("$.data", hasSize(1)));
        mockMvc.perform(get("/api/v1/assignments/" + assignmentId + "/submissions").param("graded", "true")
                        .header(HttpHeaders.AUTHORIZATION, teacherBearer))
                .andExpect(jsonPath("$.data", hasSize(0)));
    }

    @Test
    void submission_wrongTypeOrMissingContent_returns400() throws Exception {
        UUID fileAssignment = createAssignment("FILE", Instant.now().plus(1, ChronoUnit.DAYS));
        UUID linkAssignment = createAssignment("LINK", Instant.now().plus(1, ChronoUnit.DAYS));

        mockMvc.perform(fileSubmission(fileAssignment, "#!/bin/sh", "application/x-sh"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(multipart("/api/v1/assignments/" + fileAssignment + "/submissions")
                        .header(HttpHeaders.AUTHORIZATION, studentBearer))
                .andExpect(status().isBadRequest());
        mockMvc.perform(multipart("/api/v1/assignments/" + linkAssignment + "/submissions")
                        .param("link", "javascript:alert(1)").header(HttpHeaders.AUTHORIZATION, studentBearer))
                .andExpect(status().isBadRequest());
        mockMvc.perform(multipart("/api/v1/assignments/" + linkAssignment + "/submissions")
                        .param("link", "https://github.com/me/repo").header(HttpHeaders.AUTHORIZATION, studentBearer))
                .andExpect(status().isCreated());
    }

    @Test
    void ownership_outsidersGet403() throws Exception {
        UUID otherTeacher = support.user(Role.TEACHER);
        mockMvc.perform(support.postJson("/api/v1/groups/" + groupId + "/assignments",
                        support.bearer(otherTeacher, Role.TEACHER),
                        support.assignment("TEXT", Instant.now().plus(1, ChronoUnit.DAYS))))
                .andExpect(status().isForbidden());
        mockMvc.perform(support.postJson("/api/v1/groups/" + groupId + "/assignments", studentBearer,
                        support.assignment("TEXT", Instant.now().plus(1, ChronoUnit.DAYS))))
                .andExpect(status().isForbidden());

        UUID assignmentId = createAssignment("TEXT", Instant.now().plus(1, ChronoUnit.DAYS));
        UUID outsider = support.user(Role.STUDENT);
        mockMvc.perform(get("/api/v1/groups/" + groupId + "/assignments")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(outsider, Role.STUDENT)))
                .andExpect(status().isForbidden());
        mockMvc.perform(multipart("/api/v1/assignments/" + assignmentId + "/submissions").param("text", "x")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(outsider, Role.STUDENT)))
                .andExpect(status().isForbidden());

        UUID frozen = support.user(Role.STUDENT);
        support.enroll(groupId, frozen, "FROZEN");
        mockMvc.perform(multipart("/api/v1/assignments/" + assignmentId + "/submissions").param("text", "x")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(frozen, Role.STUDENT)))
                .andExpect(status().isForbidden());

        // a parent of a member sees the group's assignments
        mockMvc.perform(get("/api/v1/groups/" + groupId + "/assignments")
                        .header(HttpHeaders.AUTHORIZATION,
                                support.bearer(UUID.randomUUID(), Role.PARENT, java.util.Set.of(student))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void assignmentCreated_eventInOutbox() throws Exception {
        UUID assignmentId = createAssignment("LINK", Instant.now().plus(1, ChronoUnit.DAYS));

        assertThat(outbox.findAll()).anySatisfy(event -> {
            assertThat(event.getEventType()).isEqualTo(LearningEventPublisher.ASSIGNMENT_CREATED);
            assertThat(event.getEnvelope()).contains(assignmentId.toString());
        });
    }

    private UUID createAssignment(String type, Instant deadline) throws Exception {
        return support.id(mockMvc.perform(support.postJson("/api/v1/groups/" + groupId + "/assignments",
                        teacherBearer, support.assignment(type, deadline)))
                .andExpect(status().isCreated()).andReturn());
    }

    private MockMultipartHttpServletRequestBuilder fileSubmission(UUID assignmentId, String body, String type) {
        MockMultipartHttpServletRequestBuilder request = multipart("/api/v1/assignments/" + assignmentId + "/submissions")
                .file(new MockMultipartFile("file", "answer.pdf", type, body.getBytes()));
        request.header(HttpHeaders.AUTHORIZATION, studentBearer);
        return request;
    }
}
