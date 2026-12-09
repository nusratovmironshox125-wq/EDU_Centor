package uz.educentor.insight.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import uz.educentor.insight.domain.AttendanceCalculator;
import uz.educentor.insight.domain.risk.RiskRule;
import uz.educentor.insight.domain.risk.RiskScoreCalculator;
import uz.educentor.insight.domain.risk.Threshold;
import uz.educentor.insight.domain.risk.rules.AttendanceRateRule;
import uz.educentor.insight.domain.risk.rules.ConsecutiveAbsenceRule;
import uz.educentor.insight.domain.risk.rules.DebtRule;
import uz.educentor.insight.domain.risk.rules.GradeTrendRule;
import uz.educentor.insight.domain.risk.rules.MissedAssignmentsRule;
import uz.educentor.insight.domain.risk.rules.VideoInactivityRule;

import java.util.List;

/**
 * Builds the domain calculators from {@link InsightProperties}. A new risk signal is one more {@link RiskRule}
 * bean; the calculator receives every rule bean.
 */
@Configuration(proxyBeanMethods = false)
public class RiskConfig {

    @Bean
    AttendanceCalculator attendanceCalculator(InsightProperties properties) {
        return new AttendanceCalculator(properties.lateWeight());
    }

    @Bean
    RiskRule consecutiveAbsenceRule(InsightProperties properties) {
        var s = properties.risk().consecutiveAbsences();
        return new ConsecutiveAbsenceRule(new Threshold(s.warnCount(), s.warnPoints(), s.highCount(), s.highPoints()));
    }

    @Bean
    RiskRule attendanceRateRule(InsightProperties properties, AttendanceCalculator calculator) {
        var s = properties.risk().attendanceRate();
        return new AttendanceRateRule(s.windowDays(),
                new Threshold(s.warnBelow(), s.warnPoints(), s.highBelow(), s.highPoints()), calculator);
    }

    @Bean
    RiskRule gradeTrendRule(InsightProperties properties) {
        var s = properties.risk().gradeTrend();
        return new GradeTrendRule(s.window(), new Threshold(s.warnDrop(), s.warnPoints(), s.highDrop(), s.highPoints()));
    }

    @Bean
    RiskRule debtRule(InsightProperties properties) {
        var s = properties.risk().debt();
        return new DebtRule(new Threshold(s.warnDays(), s.warnPoints(), s.highDays(), s.highPoints()));
    }

    @Bean
    RiskRule videoInactivityRule(InsightProperties properties) {
        var s = properties.risk().video();
        return new VideoInactivityRule(s.inactiveDays(), s.points());
    }

    @Bean
    RiskRule missedAssignmentsRule(InsightProperties properties) {
        var s = properties.risk().missedAssignments();
        return new MissedAssignmentsRule(s.minCount(), s.points());
    }

    @Bean
    RiskScoreCalculator riskScoreCalculator(List<RiskRule> rules, InsightProperties properties) {
        return new RiskScoreCalculator(rules, properties.risk().yellowFrom(), properties.risk().redFrom());
    }
}
