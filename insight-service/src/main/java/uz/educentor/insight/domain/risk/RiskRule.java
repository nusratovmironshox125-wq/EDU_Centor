package uz.educentor.insight.domain.risk;

import java.util.Optional;

/**
 * One signal of the risk radar (TZ 2.2.1). A new signal is a new implementation, the calculator is not changed.
 */
public interface RiskRule {

    Optional<RiskReason> evaluate(RiskContext context);
}
