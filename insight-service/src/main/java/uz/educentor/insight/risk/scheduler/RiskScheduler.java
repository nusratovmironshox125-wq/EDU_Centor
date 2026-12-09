package uz.educentor.insight.risk.scheduler;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import uz.educentor.insight.risk.service.RiskService;

/**
 * BR-10: risk radar every Monday at 06:00 in the center's zone, with the weekly report.
 */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "educentor.insight", name = "risk-enabled", havingValue = "true",
        matchIfMissing = true)
public class RiskScheduler {

    private final RiskService risk;

    @Scheduled(cron = "${educentor.insight.risk-cron}", zone = "${educentor.insight.zone}")
    public void weekly() {
        risk.calculate(true);
    }
}
