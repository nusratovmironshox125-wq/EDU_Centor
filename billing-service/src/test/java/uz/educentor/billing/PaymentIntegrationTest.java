package uz.educentor.billing;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import uz.educentor.billing.cycle.BillingCycleService;
import uz.educentor.billing.messaging.BillingEventPublisher;
import uz.educentor.billing.payment.repository.PaymentRepository;
import uz.educentor.billing.support.BillingIntegrationTest;
import uz.educentor.common.messaging.OutboxEventRepository;
import uz.educentor.common.security.Role;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class PaymentIntegrationTest extends BillingIntegrationTest {

    @Autowired
    private PaymentRepository payments;
    @Autowired
    private BillingCycleService cycle;
    @Autowired
    private OutboxEventRepository outbox;

    @Test
    void sameIdempotencyKeyTwice_recordsOnePayment() throws Exception {
        UUID student = enrolledStudent().studentId();
        String key = UUID.randomUUID().toString();

        String first = mockMvc.perform(pay(key, student, "100000"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Idempotent-Replayed", "false"))
                .andReturn().getResponse().getContentAsString();
        String second = mockMvc.perform(pay(key, student, "100000"))
                .andExpect(status().isOk())
                .andExpect(header().string("Idempotent-Replayed", "true"))
                .andReturn().getResponse().getContentAsString();

        assertThat(objectMapper.readTree(second).get("data")).isEqualTo(objectMapper.readTree(first).get("data"));
        assertThat(payments.findByStudentIdOrderByPaidAtDesc(student)).hasSize(1);
        mockMvc.perform(pay(key, student, "999")).andExpect(status().isConflict());
        mockMvc.perform(pay(null, student, "100000")).andExpect(status().isBadRequest());
    }

    @Test
    void sameIdempotencyKeyInParallel_recordsOnePayment() throws Exception {
        UUID student = enrolledStudent().studentId();
        String key = UUID.randomUUID().toString();
        int parallel = 8;
        CountDownLatch start = new CountDownLatch(1);
        List<Callable<Integer>> calls = new ArrayList<>();
        for (int i = 0; i < parallel; i++) {
            calls.add(() -> {
                start.await();
                return mockMvc.perform(pay(key, student, "50000")).andReturn().getResponse().getStatus();
            });
        }
        List<Integer> statuses = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(parallel)) {
            List<Future<Integer>> futures = calls.stream().map(pool::submit).toList();
            start.countDown();
            for (Future<Integer> f : futures) {
                statuses.add(f.get());
            }
        }

        assertThat(statuses).filteredOn(s -> s == 201).hasSize(1);
        assertThat(statuses).filteredOn(s -> s == 200).hasSize(parallel - 1);
        assertThat(payments.findByStudentIdOrderByPaidAtDesc(student)).hasSize(1);
    }

    @Test
    void payment_closesOldestChargeFirst() throws Exception {
        Enrolled e = enrolledStudent();
        setToday(LocalDate.of(2026, 10, 1));
        cycle.createMonthlyCharges(YearMonth.of(2026, 10));

        JsonNode payment = data(mockMvc.perform(pay(UUID.randomUUID().toString(), e.studentId(), "900000"))
                .andExpect(status().isCreated()).andReturn());

        assertThat(payment.get("allocations")).hasSize(2);
        assertThat(payment.get("allocations").get(0).get("period").asText()).isEqualTo("2026-09");
        assertThat(payment.get("allocations").get(0).get("amount").decimalValue()).isEqualByComparingTo("600000");
        assertThat(payment.get("allocations").get(1).get("period").asText()).isEqualTo("2026-10");
        assertThat(payment.get("allocations").get(1).get("amount").decimalValue()).isEqualByComparingTo("300000");

        mockMvc.perform(get("/api/v1/students/" + e.studentId() + "/payment-calendar")
                        .header(HttpHeaders.AUTHORIZATION, bearer(e.studentId(), Role.STUDENT)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].status").value("PAID"))
                .andExpect(jsonPath("$.data[1].status").value("PARTIAL"))
                .andExpect(jsonPath("$.data[1].debt").value(300000.0));
        assertThat(outbox.findAll()).anyMatch(ev -> ev.getEventType().equals(BillingEventPublisher.PAYMENT_RECEIVED));
    }

    @Test
    void overpayment_isKeptAsCredit_andSpentOnNextCharge() throws Exception {
        Enrolled e = enrolledStudent();
        mockMvc.perform(pay(UUID.randomUUID().toString(), e.studentId(), "1000000"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.unallocated").value(400000.0));

        setToday(LocalDate.of(2026, 10, 1));
        cycle.createMonthlyCharges(YearMonth.of(2026, 10));

        mockMvc.perform(get("/api/v1/students/" + e.studentId() + "/debt")
                        .header(HttpHeaders.AUTHORIZATION, bearer(UUID.randomUUID(), Role.PARENT,
                                Set.of(e.studentId()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalDebt").value(200000.0))
                .andExpect(jsonPath("$.data.credit").value(0.0))
                .andExpect(jsonPath("$.data.openCharges", hasSize(1)));
    }

    @Test
    void receiptAndExport_areFiles_withAccessRules() throws Exception {
        Enrolled e = enrolledStudent();
        String paymentId = data(mockMvc.perform(pay(UUID.randomUUID().toString(), e.studentId(), "150000"))
                .andReturn()).get("id").asText();

        byte[] pdf = mockMvc.perform(get("/api/v1/payments/" + paymentId + "/receipt")
                        .header(HttpHeaders.AUTHORIZATION, bearer(e.studentId(), Role.STUDENT)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, "application/pdf"))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(pdf, 0, 4)).isEqualTo("%PDF");
        mockMvc.perform(get("/api/v1/payments/" + paymentId + "/receipt")
                        .header(HttpHeaders.AUTHORIZATION, bearer(user(Role.STUDENT), Role.STUDENT)))
                .andExpect(status().isForbidden());

        setToday(LocalDate.of(2026, 9, 20));
        byte[] xlsx = mockMvc.perform(get("/api/v1/payments/debtors/export")
                        .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(xlsx, 0, 2)).isEqualTo("PK");
    }

    @Test
    void statusBoard_teacherSeesBadgesWithoutAmounts() throws Exception {
        Enrolled e = enrolledStudent();
        UUID other = user(Role.STUDENT);
        enroll(e.groupId(), other, "ACTIVE", LocalDate.of(2026, 9, 1));
        mockMvc.perform(pay(UUID.randomUUID().toString(), e.studentId(), "600000")).andExpect(status().isCreated());

        String body = mockMvc.perform(get("/api/v1/payments/status").param("groupId", e.groupId().toString())
                        .header(HttpHeaders.AUTHORIZATION, bearer(e.teacherId(), Role.TEACHER)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(2)))
                .andExpect(jsonPath("$.data[?(@.studentId == '" + e.studentId() + "')].status").value("PAID"))
                .andReturn().getResponse().getContentAsString();
        assertThat(body).doesNotContain("debt").doesNotContain("600000");

        mockMvc.perform(get("/api/v1/payments/status").param("groupId", e.groupId().toString())
                        .header(HttpHeaders.AUTHORIZATION, admin))
                .andExpect(jsonPath("$.data[?(@.studentId == '" + other + "')].debt").value(600000.0));
        mockMvc.perform(get("/api/v1/payments/status").param("groupId", e.groupId().toString())
                        .header(HttpHeaders.AUTHORIZATION, bearer(user(Role.TEACHER), Role.TEACHER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/students/" + e.studentId() + "/payments")
                        .header(HttpHeaders.AUTHORIZATION, bearer(e.teacherId(), Role.TEACHER)))
                .andExpect(status().isForbidden());
        mockMvc.perform(pay(bearer(e.teacherId(), Role.TEACHER), UUID.randomUUID().toString(), e.studentId(), "1"))
                .andExpect(status().isForbidden());
    }

    private Enrolled enrolledStudent() {
        UUID teacher = user(Role.TEACHER);
        UUID groupId = group(teacher);
        UUID student = user(Role.STUDENT);
        enroll(groupId, student, "ACTIVE", LocalDate.of(2026, 9, 1));
        return new Enrolled(teacher, groupId, student);
    }

    private record Enrolled(UUID teacherId, UUID groupId, UUID studentId) {
    }
}
