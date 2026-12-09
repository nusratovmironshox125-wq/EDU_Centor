package uz.educentor.insight;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import uz.educentor.common.messaging.EventEnvelope;
import uz.educentor.common.security.Role;
import uz.educentor.insight.attendance.dto.AttendanceStatsRow;
import uz.educentor.insight.attendance.service.AttendanceInsightService;
import uz.educentor.insight.grade.dto.GradeStatsRow;
import uz.educentor.insight.grade.service.GradeInsightService;
import uz.educentor.insight.payment.service.PaymentInsightService;
import uz.educentor.insight.support.InsightIntegrationTest;
import uz.educentor.insight.video.service.VideoInsightService;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * DoD: an event that arrives twice does not break an aggregate. Also re-marked and late events.
 */
class AggregateIdempotencyIntegrationTest extends InsightIntegrationTest {

    @Autowired
    private AttendanceInsightService attendance;
    @Autowired
    private GradeInsightService grades;
    @Autowired
    private PaymentInsightService payments;
    @Autowired
    private VideoInsightService videos;

    private UUID groupId;
    private UUID student;

    @BeforeEach
    void setUpGroup() {
        groupId = fx.group(fx.user(Role.TEACHER));
        student = fx.user(Role.STUDENT);
        fx.enroll(groupId, student, TODAY.minusMonths(1));
    }

    @Test
    void sameEventTwice_isCountedOnce() {
        EventEnvelope marked = fx.attendance(groupId, student, TODAY.minusDays(1), "PRESENT", NOW);

        assertThat(fx.deliver(marked)).isTrue();
        assertThat(fx.deliver(marked)).isFalse();
        // The same fact under a new event id (a producer retry) is not counted again either.
        fx.deliver(fx.attendance(groupId, student, TODAY.minusDays(1), "PRESENT", NOW));

        AttendanceStatsRow stats = attendance.stats(student, groupId).orElseThrow();
        assertThat(stats.total()).isEqualTo(1);
        assertThat(stats.present()).isEqualTo(1);
        assertThat(stats.percent()).isEqualByComparingTo("100");
    }

    @Test
    void remarkedAttendance_replacesTheMark_andAnOlderEventDoesNotWin() {
        fx.deliver(fx.attendance(groupId, student, TODAY.minusDays(2), "ABSENT", NOW.minusSeconds(60)));
        fx.deliver(fx.attendance(groupId, student, TODAY.minusDays(1), "LATE", NOW.minusSeconds(60)));
        fx.deliver(fx.attendance(groupId, student, TODAY.minusDays(2), "PRESENT", NOW));
        // arrives late, but was sent before the correction
        fx.deliver(fx.attendance(groupId, student, TODAY.minusDays(2), "ABSENT", NOW.minusSeconds(30)));

        AttendanceStatsRow stats = attendance.stats(student, groupId).orElseThrow();
        assertThat(stats.total()).isEqualTo(2);
        assertThat(stats.present()).isEqualTo(1);
        assertThat(stats.late()).isEqualTo(1);
        assertThat(stats.absent()).isZero();
        assertThat(stats.percent()).isEqualByComparingTo("75.00");
    }

    @Test
    void gradeEventsTwice_andChangedGrade() {
        UUID gradeId = UUID.randomUUID();
        EventEnvelope first = fx.grade(groupId, student, gradeId, "ASSIGNMENT", UUID.randomUUID(), 60, NOW);
        fx.deliver(first);
        fx.deliver(first);
        fx.deliver(fx.grade(groupId, student, UUID.randomUUID(), "MANUAL", null, 90, NOW.plusSeconds(1)));
        // the teacher changes the first grade
        fx.deliver(fx.grade(groupId, student, gradeId, "ASSIGNMENT", UUID.randomUUID(), 80, NOW.plusSeconds(2)));

        GradeStatsRow stats = grades.stats(student, groupId).orElseThrow();
        assertThat(stats.count()).isEqualTo(2);
        assertThat(stats.average()).isEqualByComparingTo("85");
        assertThat(stats.lastValues()).extracting(Number::intValue).containsExactly(80, 90);
    }

    @Test
    void videoCompletedTwice_countsOnce_andPaymentKeepsNewestStatus() {
        UUID video = UUID.randomUUID();
        fx.deliver(fx.videoCompleted(groupId, student, video, NOW));
        fx.deliver(fx.videoCompleted(groupId, student, video, NOW.plusSeconds(5)));
        fx.deliver(fx.videoCompleted(groupId, student, UUID.randomUUID(), NOW));
        assertThat(videos.ofGroups(List.of(groupId)).get(student).get(groupId).completedCount()).isEqualTo(2);

        fx.deliver(fx.paymentStatus(groupId, student, "2026-10", "PAID", "0.00", 0, NOW));
        fx.deliver(fx.paymentStatus(groupId, student, "2026-10", "OVERDUE", "500000.00", 3,
                NOW.minus(Duration.ofDays(1))));
        assertThat(payments.ofStudent(student)).singleElement()
                .satisfies(row -> assertThat(row.status()).isEqualTo("PAID"));
    }
}
