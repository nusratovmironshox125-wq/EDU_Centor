package uz.educentor.insight.messaging;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import uz.educentor.common.messaging.EventPublisher;
import uz.educentor.common.messaging.OutboundEvent;
import uz.educentor.common.messaging.Topics;
import uz.educentor.insight.domain.risk.RiskReason;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Publishes {@code edu.insight} events (see docs/events.md). Keyed by student.
 */
@Component
@RequiredArgsConstructor
public class InsightEventPublisher {

    public static final String RISK_LEVEL_CHANGED = "risk.level-changed";
    public static final String WEEKLY_REPORT_READY = "weekly-report.ready";
    private static final int VERSION = 1;

    private final EventPublisher publisher;

    public void riskLevelChanged(UUID riskScoreId, RiskChangedPayload payload) {
        publisher.publish(new OutboundEvent(Topics.INSIGHT, payload.studentId().toString(), RISK_LEVEL_CHANGED,
                VERSION, riskScoreId, payload));
    }

    public void weeklyReportReady(UUID riskScoreId, WeeklyReportPayload payload) {
        publisher.publish(new OutboundEvent(Topics.INSIGHT, payload.studentId().toString(), WEEKLY_REPORT_READY,
                VERSION, riskScoreId, payload));
    }

    public record RiskChangedPayload(UUID studentId, UUID groupId, String groupName, UUID teacherId, LocalDate week,
                                     String previousLevel, String level, int score, List<RiskReason> reasons) {
    }

    public record WeeklyReportPayload(UUID studentId, UUID groupId, String groupName, LocalDate week,
                                      BigDecimal attendancePercent, BigDecimal averageGrade, String paymentStatus,
                                      BigDecimal debt, String riskLevel, int riskScore) {
    }
}
