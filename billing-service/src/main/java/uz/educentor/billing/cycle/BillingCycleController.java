package uz.educentor.billing.cycle;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import uz.educentor.common.api.ResponseFactory;

import java.time.YearMonth;
import java.util.Map;

/**
 * Runs the scheduled billing jobs by hand (after downtime, or to load demo data for past months).
 * Both runs are safe to repeat.
 */
@Tag(name = "Billing cycle")
@RestController
@RequestMapping("/api/v1/billing")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class BillingCycleController {

    private final BillingCycleService cycle;
    private final ResponseFactory responses;

    @Operation(summary = "Create the monthly charges of a period (YYYY-MM, not in the future); existing ones are kept")
    @ApiResponses({@ApiResponse(responseCode = "200", description = "OK"),
            @ApiResponse(responseCode = "400", description = "Period is in the future")})
    @PostMapping("/charges")
    public uz.educentor.common.api.ApiResponse<Map<String, Integer>> createCharges(
            @RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth period) {
        return responses.ok(Map.of("created", cycle.createMonthlyCharges(period)));
    }

    @Operation(summary = "Recalculate charge statuses now (the daily 00:30 run)")
    @PostMapping("/statuses/recalculate")
    public uz.educentor.common.api.ApiResponse<Map<String, Integer>> recalculateStatuses() {
        return responses.ok(Map.of("changed", cycle.updateStatuses()));
    }
}
