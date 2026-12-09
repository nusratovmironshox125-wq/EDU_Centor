package uz.educentor.learning;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import uz.educentor.common.security.Role;
import uz.educentor.learning.support.LearningIntegrationTest;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GradebookIntegrationTest extends LearningIntegrationTest {

    @Test
    void gradebook_finalGradeUsesWeightsAndScheme() throws Exception {
        UUID teacher = support.user(Role.TEACHER);
        String teacherBearer = support.bearer(teacher, Role.TEACHER);
        UUID groupId = support.group(teacher);
        UUID ali = support.user(Role.STUDENT);
        UUID vali = support.user(Role.STUDENT);
        support.enroll(groupId, ali, "ACTIVE");
        support.enroll(groupId, vali, "ACTIVE");

        exam(teacherBearer, groupId, ali, "Midterm", 90);
        exam(teacherBearer, groupId, ali, "Final", 80);
        mockMvc.perform(support.postJson("/api/v1/groups/" + groupId + "/grades", teacherBearer, Map.of(
                        "studentId", ali, "component", "ASSIGNMENT", "title", "Homework", "valuePercent", 60)))
                .andExpect(status().isCreated());

        // ali: EXAM 85 (w 40), ASSIGNMENT 60 (w 40), QUIZ none -> (85*40 + 60*40) / 80 = 72.5 -> FIVE_SCALE "4"
        mockMvc.perform(get("/api/v1/students/" + ali + "/grades").header(HttpHeaders.AUTHORIZATION,
                        support.bearer(UUID.randomUUID(), Role.PARENT, Set.of(ali))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.groups[0].finalGrade.percent").value(72.5))
                .andExpect(jsonPath("$.data.groups[0].finalGrade.grade").value("4"))
                .andExpect(jsonPath("$.data.groups[0].finalGrade.componentAverages.EXAM").value(85.0));

        mockMvc.perform(get("/api/v1/groups/" + groupId + "/gradebook").header(HttpHeaders.AUTHORIZATION, teacherBearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.students.length()").value(2))
                .andExpect(jsonPath("$.data.students[?(@.studentId == '" + ali + "')].finalGrade.grade").value("4"))
                .andExpect(jsonPath("$.data.students[?(@.studentId == '" + vali + "')].gradeCount").value(0));
    }

    @Test
    void grades_accessRules() throws Exception {
        UUID teacher = support.user(Role.TEACHER);
        UUID groupId = support.group(teacher);
        UUID student = support.user(Role.STUDENT);
        support.enroll(groupId, student, "ACTIVE");
        UUID outsider = support.user(Role.STUDENT);

        mockMvc.perform(get("/api/v1/students/" + student + "/grades")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(outsider, Role.STUDENT)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/students/" + student + "/grades")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(UUID.randomUUID(), Role.PARENT)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/students/" + student + "/grades")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(support.user(Role.TEACHER), Role.TEACHER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/students/" + student + "/grades")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(teacher, Role.TEACHER)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/groups/" + groupId + "/gradebook")
                        .header(HttpHeaders.AUTHORIZATION, support.bearer(support.user(Role.TEACHER), Role.TEACHER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(support.postJson("/api/v1/groups/" + groupId + "/grades", support.bearer(teacher, Role.TEACHER),
                        Map.of("studentId", outsider, "title", "Exam", "valuePercent", 50)))
                .andExpect(status().isBadRequest());
        mockMvc.perform(support.postJson("/api/v1/groups/" + groupId + "/grades", support.bearer(teacher, Role.TEACHER),
                        Map.of("studentId", student, "title", "Exam", "valuePercent", 101)))
                .andExpect(status().isBadRequest());
    }

    private void exam(String bearer, UUID groupId, UUID studentId, String title, int percent) throws Exception {
        mockMvc.perform(support.postJson("/api/v1/groups/" + groupId + "/grades", bearer, Map.of(
                        "studentId", studentId, "title", title, "valuePercent", percent)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.component").value("EXAM"));
    }
}
