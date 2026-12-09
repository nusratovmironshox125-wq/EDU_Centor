package uz.educentor.insight;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import uz.educentor.common.security.Role;
import uz.educentor.insight.support.InsightIntegrationTest;

import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Four dashboards, statistics and the attendance report with BR-14 and BR-15.
 */
class DashboardIntegrationTest extends InsightIntegrationTest {

    private UUID admin;
    private UUID teacher;
    private UUID groupId;
    private UUID student;
    private UUID classmate;
    private UUID parent;

    @BeforeEach
    void setUpData() {
        admin = fx.user(Role.ADMIN);
        teacher = fx.user(Role.TEACHER);
        groupId = fx.group(teacher);
        student = fx.user(Role.STUDENT);
        classmate = fx.user(Role.STUDENT);
        parent = fx.user(Role.PARENT);
        fx.link(parent, student);
        fx.enroll(groupId, student, TODAY.minusMonths(1));
        fx.enroll(groupId, classmate, TODAY.minusMonths(1));
        fx.deliver(fx.attendance(groupId, student, TODAY.minusDays(3), "PRESENT", NOW));
        fx.deliver(fx.attendance(groupId, student, TODAY.minusDays(1), "LATE", NOW));
        fx.deliver(fx.attendance(groupId, classmate, TODAY.minusDays(3), "ABSENT", NOW));
        fx.deliver(fx.grade(groupId, student, UUID.randomUUID(), "MANUAL", null, 80, NOW));
        fx.deliver(fx.paymentStatus(groupId, student, "2026-10", "OVERDUE", "250000.00", 2, NOW));
        fx.deliver(fx.paymentStatus(groupId, classmate, "2026-10", "PAID", "0.00", 0, NOW));
    }

    @Test
    void teacher_seesBadgesWithoutAmounts() throws Exception {
        JsonNode dashboard = fetch("/api/v1/dashboard/teacher", fx.bearer(teacher, Role.TEACHER));
        assertThat(dashboard.get("groups")).hasSize(1);
        JsonNode group = dashboard.get("groups").get(0);
        assertThat(group.get("students").asInt()).isEqualTo(2);
        assertThat(group.get("paymentStatusCounts").get("OVERDUE").asInt()).isEqualTo(1);
        assertThat(group.get("rows")).allSatisfy(row -> {
            assertThat(row.get("paymentStatus").isNull()).isFalse();
            assertThat(row.get("debt").isNull()).isTrue();
        });

        JsonNode stats = fetch("/api/v1/students/" + student + "/stats", fx.bearer(teacher, Role.TEACHER));
        assertThat(stats.get("totalDebt").isNull()).isTrue();
        assertThat(stats.get("groups").get(0).get("debt").isNull()).isTrue();
    }

    @Test
    void admin_seesAmounts() throws Exception {
        JsonNode stats = fetch("/api/v1/groups/" + groupId + "/stats", fx.bearer(admin, Role.ADMIN));
        assertThat(stats.get("attendancePercent").decimalValue()).isEqualByComparingTo("37.50");
        JsonNode row = stats.get("rows").findValues("studentId").stream()
                .filter(id -> id.asText().equals(student.toString())).findFirst().map(id -> stats.get("rows"))
                .orElseThrow();
        assertThat(row.toString()).contains("250000");

        JsonNode center = fetch("/api/v1/dashboard/admin", fx.bearer(admin, Role.ADMIN));
        assertThat(center.get("activeStudents").asInt()).isGreaterThanOrEqualTo(2);
        assertThat(center.get("totalDebt").decimalValue()).isGreaterThanOrEqualTo(new java.math.BigDecimal("250000"));
        assertThat(center.get("groups").findValuesAsText("groupId")).contains(groupId.toString());
    }

    @Test
    void studentAndParent_seeOwnData() throws Exception {
        JsonNode own = fetch("/api/v1/dashboard/student", fx.bearer(student, Role.STUDENT));
        JsonNode group = own.get("groups").get(0);
        assertThat(group.get("attendancePercent").decimalValue()).isEqualByComparingTo("75.00");
        assertThat(group.get("averageGrade").decimalValue()).isEqualByComparingTo("80");
        assertThat(group.get("paymentStatus").asText()).isEqualTo("OVERDUE");
        assertThat(own.get("totalDebt").decimalValue()).isEqualByComparingTo("250000");

        fetch("/api/v1/dashboard/parent/" + student, fx.bearer(parent, Role.PARENT, Set.of(student)));
        mockMvc.perform(get("/api/v1/dashboard/parent/" + classmate)
                        .header(HttpHeaders.AUTHORIZATION, fx.bearer(parent, Role.PARENT, Set.of(student))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/students/" + classmate + "/stats")
                        .header(HttpHeaders.AUTHORIZATION, fx.bearer(student, Role.STUDENT)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/dashboard/admin")
                        .header(HttpHeaders.AUTHORIZATION, fx.bearer(teacher, Role.TEACHER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/groups/" + groupId + "/stats")
                        .header(HttpHeaders.AUTHORIZATION, fx.bearer(fx.user(Role.TEACHER), Role.TEACHER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void cachedDashboard_isRefreshedAfterNewEvent() throws Exception {
        String bearer = fx.bearer(student, Role.STUDENT);
        assertThat(fetch("/api/v1/dashboard/student", bearer).get("groups").get(0).get("lessons").asInt())
                .isEqualTo(2);

        fx.deliver(fx.attendance(groupId, student, TODAY, "ABSENT", NOW));

        JsonNode refreshed = fetch("/api/v1/dashboard/student", bearer).get("groups").get(0);
        assertThat(refreshed.get("lessons").asInt()).isEqualTo(3);
        assertThat(refreshed.get("absent").asInt()).isEqualTo(1);
    }

    @Test
    void attendanceReport_forPeriod() throws Exception {
        JsonNode report = data(mockMvc.perform(get("/api/v1/reports/attendance")
                        .param("groupId", groupId.toString()).param("from", TODAY.minusDays(2).toString())
                        .param("to", TODAY.toString())
                        .header(HttpHeaders.AUTHORIZATION, fx.bearer(teacher, Role.TEACHER)))
                .andExpect(status().isOk()).andReturn());
        assertThat(report.get("rows")).hasSize(1);
        assertThat(report.get("rows").get(0).get("late").asInt()).isEqualTo(1);
        assertThat(report.get("rows").get(0).get("percent").decimalValue()).isEqualByComparingTo("50.00");

        mockMvc.perform(get("/api/v1/reports/attendance")
                        .header(HttpHeaders.AUTHORIZATION, fx.bearer(teacher, Role.TEACHER)))
                .andExpect(status().isForbidden());
    }

    private JsonNode fetch(String url, String bearer) throws Exception {
        return data(mockMvc.perform(get(url)
                        .header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk()).andReturn());
    }
}
