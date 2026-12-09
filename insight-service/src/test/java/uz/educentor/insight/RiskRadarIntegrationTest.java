package uz.educentor.insight;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import uz.educentor.common.messaging.OutboxEvent;
import uz.educentor.common.messaging.OutboxEventRepository;
import uz.educentor.common.security.Role;
import uz.educentor.insight.domain.risk.RiskLevel;
import uz.educentor.insight.domain.risk.rules.ConsecutiveAbsenceRule;
import uz.educentor.insight.domain.risk.rules.MissedAssignmentsRule;
import uz.educentor.insight.messaging.InsightEventPublisher;
import uz.educentor.insight.risk.dto.RiskRow;
import uz.educentor.insight.risk.service.RiskService;
import uz.educentor.insight.support.InsightIntegrationTest;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * BR-10 end to end: facts → weekly score → risk.level-changed once → API.
 */
class RiskRadarIntegrationTest extends InsightIntegrationTest {

    @Autowired
    private RiskService risk;
    @Autowired
    private OutboxEventRepository outbox;

    private UUID teacher;
    private UUID groupId;
    private UUID atRisk;
    private UUID fine;

    @BeforeEach
    void setUpGroup() {
        teacher = fx.user(Role.TEACHER);
        groupId = fx.group(teacher);
        atRisk = fx.user(Role.STUDENT);
        fine = fx.user(Role.STUDENT);
        fx.enroll(groupId, atRisk, TODAY.minusMonths(1));
        fx.enroll(groupId, fine, TODAY.minusMonths(1));
        for (int day : new int[]{5, 7, 9}) {
            fx.deliver(fx.attendance(groupId, atRisk, TODAY.minusDays(12 - day), "ABSENT", NOW));
            fx.deliver(fx.attendance(groupId, fine, TODAY.minusDays(12 - day), "PRESENT", NOW));
        }
        fx.deliver(fx.paymentStatus(groupId, atRisk, "2026-10", "OVERDUE", "500000.00", 8, NOW));
    }

    @Test
    void threeAbsencesAndDebt_turnRed_withOneEvent() {
        risk.calculate(false);

        Map<UUID, RiskRow> scores = risk.latestOf(List.of(groupId)).entrySet().stream()
                .collect(java.util.stream.Collectors.toMap(Map.Entry::getKey, e -> e.getValue().get(groupId)));
        RiskRow red = scores.get(atRisk);
        // 30 (3 absences in a row) + 20 (0% attendance in 30 days) + 10 (8 days overdue)
        assertThat(red.score()).isEqualTo(60);
        assertThat(red.level()).isEqualTo(RiskLevel.RED);
        assertThat(red.reasons()).extracting("code").contains(ConsecutiveAbsenceRule.CODE);
        assertThat(scores.get(fine).level()).isEqualTo(RiskLevel.GREEN);

        assertThat(events(atRisk, InsightEventPublisher.RISK_LEVEL_CHANGED)).singleElement()
                .satisfies(event -> assertThat(compact(event)).contains("\"level\":\"RED\"")
                        .contains("\"previousLevel\":null").contains(teacher.toString()));
        assertThat(events(fine, InsightEventPublisher.RISK_LEVEL_CHANGED)).isEmpty();

        // Same level again (same week, then next week): no new message.
        risk.calculate(false);
        clock.set(NOW.plus(Duration.ofDays(7)));
        risk.calculate(false);
        assertThat(events(atRisk, InsightEventPublisher.RISK_LEVEL_CHANGED)).hasSize(1);
    }

    @Test
    void levelGoingDown_isAlsoAChange_andWeeklyReportIsPublished() {
        risk.calculate(false);
        fx.deliver(fx.attendance(groupId, atRisk, TODAY, "PRESENT", NOW));
        fx.deliver(fx.paymentStatus(groupId, atRisk, "2026-10", "PAID", "0.00", 0, NOW.plusSeconds(1)));

        risk.calculate(true);

        List<OutboxEvent> changes = events(atRisk, InsightEventPublisher.RISK_LEVEL_CHANGED);
        assertThat(changes).hasSize(2);
        assertThat(compact(changes.get(1))).contains("\"previousLevel\":\"RED\"");
        assertThat(events(fine, InsightEventPublisher.WEEKLY_REPORT_READY)).hasSize(1);
    }

    @Test
    void missedAssignments_countOnlyUnsubmittedAndUngraded() {
        UUID submitted = UUID.randomUUID();
        UUID graded = UUID.randomUUID();
        for (UUID id : List.of(submitted, graded, UUID.randomUUID(), UUID.randomUUID())) {
            fx.deliver(fx.assignment(groupId, id, NOW.minus(Duration.ofDays(2))));
        }
        // before the student joined: not counted
        fx.deliver(fx.assignment(groupId, UUID.randomUUID(), NOW.minus(Duration.ofDays(60))));
        // deadline still ahead: not counted
        fx.deliver(fx.assignment(groupId, UUID.randomUUID(), NOW.plus(Duration.ofDays(2))));
        fx.deliver(fx.submission(groupId, submitted, fine, NOW.minus(Duration.ofDays(3))));
        fx.deliver(fx.grade(groupId, fine, UUID.randomUUID(), "ASSIGNMENT", graded, 70, NOW));

        risk.calculate(false);

        RiskRow row = risk.latestOf(List.of(groupId)).get(fine).get(groupId);
        assertThat(row.reasons()).singleElement().satisfies(reason -> {
            assertThat(reason.code()).isEqualTo(MissedAssignmentsRule.CODE);
            assertThat(reason.detail()).startsWith("2 ");
        });
        assertThat(row.score()).isEqualTo(15);
    }

    @Test
    void api_teacherSeesOwnGroupsOnly() throws Exception {
        risk.calculate(false);
        UUID otherTeacher = fx.user(Role.TEACHER);

        JsonNode red = data(mockMvc.perform(get("/api/v1/risk/students").param("level", "RED")
                        .header(HttpHeaders.AUTHORIZATION, fx.bearer(teacher, Role.TEACHER)))
                .andExpect(status().isOk()).andReturn());
        assertThat(red).hasSize(1);
        assertThat(red.get(0).get("studentId").asText()).isEqualTo(atRisk.toString());
        assertThat(red.get(0).get("fullName").asText()).startsWith("student");
        assertThat(red.get(0).get("reasons")).isNotEmpty();

        JsonNode dashboard = data(mockMvc.perform(get("/api/v1/dashboard/teacher")
                        .header(HttpHeaders.AUTHORIZATION, fx.bearer(teacher, Role.TEACHER)))
                .andExpect(status().isOk()).andReturn());
        assertThat(dashboard.get("atRisk").get(0).get("fullName").asText()).startsWith("student");
        assertThat(dashboard.get("atRisk").get(0).get("groupName").asText()).isNotBlank();

        JsonNode foreign = data(mockMvc.perform(get("/api/v1/risk/students")
                        .header(HttpHeaders.AUTHORIZATION, fx.bearer(otherTeacher, Role.TEACHER)))
                .andExpect(status().isOk()).andReturn());
        assertThat(foreign).isEmpty();
        mockMvc.perform(get("/api/v1/risk/students").param("groupId", groupId.toString())
                        .header(HttpHeaders.AUTHORIZATION, fx.bearer(otherTeacher, Role.TEACHER)))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/students/{id}/risk", atRisk)
                        .header(HttpHeaders.AUTHORIZATION, fx.bearer(teacher, Role.TEACHER)))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/students/{id}/risk", atRisk)
                        .header(HttpHeaders.AUTHORIZATION, fx.bearer(otherTeacher, Role.TEACHER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/students/{id}/risk", atRisk)
                        .header(HttpHeaders.AUTHORIZATION, fx.bearer(atRisk, Role.STUDENT)))
                .andExpect(status().isForbidden());
    }

    /** The envelope is stored as jsonb, which adds spaces after separators. */
    private static String compact(OutboxEvent event) {
        return event.getEnvelope().replace(" ", "");
    }

    private List<OutboxEvent> events(UUID student, String type) {
        return outbox.findAll().stream()
                .filter(e -> e.getEventType().equals(type) && e.getMessageKey().equals(student.toString()))
                .sorted(java.util.Comparator.comparing(OutboxEvent::getCreatedAt))
                .toList();
    }
}
