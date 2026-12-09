package uz.educentor.billing;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import uz.educentor.billing.charge.repository.ChargeRepository;
import uz.educentor.billing.cycle.BillingCycleService;
import uz.educentor.billing.domain.PaymentStatus;
import uz.educentor.billing.support.BillingIntegrationTest;
import uz.educentor.common.security.Role;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ChargeCycleIntegrationTest extends BillingIntegrationTest {

    @Autowired
    private BillingCycleService cycle;
    @Autowired
    private ChargeRepository charges;

    @Test
    void monthlyRun_twice_createsOneChargePerEnrollment_andSkipsFrozen() {
        UUID groupId = group(user(Role.TEACHER));
        UUID ali = user(Role.STUDENT);
        UUID vali = user(Role.STUDENT);
        UUID gani = user(Role.STUDENT);
        UUID aliEnrollment = enroll(groupId, ali, "ACTIVE", LocalDate.of(2026, 9, 1));
        enroll(groupId, vali, "ACTIVE", LocalDate.of(2026, 9, 1));
        UUID ganiEnrollment = enroll(groupId, gani, "FROZEN", LocalDate.of(2026, 9, 1));

        setToday(LocalDate.of(2026, 10, 1));
        cycle.createMonthlyCharges(YearMonth.of(2026, 10));
        int second = cycle.createMonthlyCharges(YearMonth.of(2026, 10));

        assertThat(second).isZero();
        assertThat(charges.findByGroupIdAndPeriod(groupId, "2026-10")).hasSize(2);
        assertThat(charges.findByEnrollmentIdAndPeriod(aliEnrollment, "2026-10")).get()
                .satisfies(c -> {
                    assertThat(c.getAmount()).isEqualByComparingTo(PRICE);
                    assertThat(c.getDueDate()).isEqualTo(LocalDate.of(2026, 10, 10));
                    assertThat(c.getStatus()).isEqualTo(PaymentStatus.PENDING);
                });
        assertThat(charges.findByEnrollmentIdAndPeriod(ganiEnrollment, "2026-10")).isEmpty();
    }

    @Test
    void enrollmentMidMonth_chargedForRemainingDays_withLaterDueDate() {
        setToday(LocalDate.of(2026, 9, 16));
        UUID groupId = group(user(Role.TEACHER));
        UUID student = user(Role.STUDENT);
        UUID enrollmentId = enroll(groupId, student, "ACTIVE", LocalDate.of(2026, 9, 16));

        assertThat(charges.findByEnrollmentIdAndPeriod(enrollmentId, "2026-09")).get()
                .satisfies(c -> {
                    assertThat(c.getAmount()).isEqualByComparingTo("300000.00");
                    assertThat(c.getDueDate()).isEqualTo(LocalDate.of(2026, 9, 25));
                });
    }

    @Test
    void discountAndTariff_applyToNewCharges() throws Exception {
        UUID groupId = group(user(Role.TEACHER));
        UUID student = user(Role.STUDENT);
        UUID enrollmentId = enroll(groupId, student, "ACTIVE", LocalDate.of(2026, 9, 1));
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/tariffs")
                        .header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of("groupId", groupId, "monthlyPrice", 800000,
                                "validFrom", "2026-10"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.coursePrice").value(600000.0))
                .andExpect(jsonPath("$.data.currentPrice").value(600000.0));
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/discounts")
                        .header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType("application/json")
                        .content(objectMapper.writeValueAsString(Map.of("studentId", student, "type", "SIBLING",
                                "percent", 25, "validFrom", "2026-10-01"))))
                .andExpect(status().isCreated());

        setToday(LocalDate.of(2026, 10, 1));
        cycle.createMonthlyCharges(YearMonth.of(2026, 10));

        assertThat(charges.findByEnrollmentIdAndPeriod(enrollmentId, "2026-09")).get()
                .satisfies(c -> assertThat(c.getAmount()).isEqualByComparingTo(PRICE));
        assertThat(charges.findByEnrollmentIdAndPeriod(enrollmentId, "2026-10")).get()
                .satisfies(c -> {
                    assertThat(c.getBaseAmount()).isEqualByComparingTo("800000.00");
                    assertThat(c.getDiscountAmount()).isEqualByComparingTo("200000.00");
                    assertThat(c.getAmount()).isEqualByComparingTo("600000.00");
                });
    }

    @Test
    void dailyRun_marksOverdue_andFreezeMarksFrozen() throws Exception {
        UUID groupId = group(user(Role.TEACHER));
        UUID late = user(Role.STUDENT);
        UUID frozen = user(Role.STUDENT);
        UUID lateEnrollment = enroll(groupId, late, "ACTIVE", LocalDate.of(2026, 9, 1));
        UUID frozenEnrollment = enroll(groupId, frozen, "ACTIVE", LocalDate.of(2026, 9, 1));
        enroll(groupId, frozen, "FROZEN", LocalDate.of(2026, 9, 1));

        setToday(LocalDate.of(2026, 9, 18));
        assertThat(cycle.updateStatuses()).isGreaterThanOrEqualTo(1);

        assertThat(charges.findByEnrollmentIdAndPeriod(lateEnrollment, "2026-09")).get()
                .satisfies(c -> assertThat(c.getStatus()).isEqualTo(PaymentStatus.OVERDUE));
        assertThat(charges.findByEnrollmentIdAndPeriod(frozenEnrollment, "2026-09")).get()
                .satisfies(c -> assertThat(c.getStatus()).isEqualTo(PaymentStatus.FROZEN));

        mockMvc.perform(get("/api/v1/payments/debtors").param("groupId", groupId.toString()).param("minDays", "7")
                        .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(1)))
                .andExpect(jsonPath("$.data.content[0].studentId").value(late.toString()))
                .andExpect(jsonPath("$.data.content[0].overdueDays").value(8))
                .andExpect(jsonPath("$.data.content[0].debt").value(600000.0));
        mockMvc.perform(get("/api/v1/payments/debtors").param("groupId", groupId.toString()).param("minDays", "9")
                        .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.data.content", hasSize(0)));
    }

    @Test
    void adminRunsPastChargesAndStatusesByHand_futurePeriodRejected_teacherForbidden() throws Exception {
        setToday(LocalDate.of(2026, 11, 15));
        UUID teacher = user(Role.TEACHER);
        UUID groupId = group(teacher);
        UUID student = user(Role.STUDENT);
        UUID enrollment = enroll(groupId, student, "ACTIVE", LocalDate.of(2026, 9, 1));

        mockMvc.perform(post("/api/v1/billing/charges").param("period", "2026-09")
                        .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.created").value(1));
        mockMvc.perform(post("/api/v1/billing/charges").param("period", "2026-09")
                        .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.data.created").value(0));
        mockMvc.perform(post("/api/v1/billing/charges").param("period", "2026-12")
                        .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/billing/statuses/recalculate").header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.changed").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
        assertThat(charges.findByEnrollmentIdAndPeriod(enrollment, "2026-09")).get()
                .satisfies(c -> assertThat(c.getStatus()).isEqualTo(PaymentStatus.OVERDUE));

        mockMvc.perform(post("/api/v1/billing/statuses/recalculate")
                        .header(HttpHeaders.AUTHORIZATION, bearer(teacher, Role.TEACHER)))
                .andExpect(status().isForbidden());
    }
}
