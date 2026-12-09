package uz.educentor.academic.group;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import uz.educentor.academic.enrollment.entity.EnrollmentStatus;
import uz.educentor.academic.enrollment.repository.EnrollmentRepository;
import uz.educentor.academic.group.repository.GroupRepository;
import uz.educentor.academic.support.AcademicTestSupport;
import uz.educentor.common.replica.UserProfileRepository;
import uz.educentor.common.security.JwtTokenService;
import uz.educentor.common.security.Role;
import uz.educentor.common.test.ServiceIntegrationTest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * BR-01: with one free seat, exactly one of 50 parallel enrollments wins and the rest get 409.
 */
@ServiceIntegrationTest
@AutoConfigureMockMvc
class GroupCapacityConcurrencyTest {

    private static final int PARALLEL_REQUESTS = 50;
    private static final int CAPACITY = 3;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserProfileRepository profiles;
    @Autowired
    private JwtTokenService tokens;
    @Autowired
    private GroupRepository groups;
    @Autowired
    private EnrollmentRepository enrollments;

    private AcademicTestSupport support;

    @BeforeEach
    void setUp() {
        support = new AcademicTestSupport(mockMvc, objectMapper, profiles, tokens);
    }

    @Test
    void enroll_fiftyParallelRequestsForLastSeat_exactlyOneSucceeds() throws Exception {
        String admin = support.adminBearer();
        UUID groupId = support.createGroup(admin, support.createCourse(admin), support.user(Role.TEACHER), CAPACITY);
        for (int i = 0; i < CAPACITY - 1; i++) {
            support.enroll(admin, groupId, support.user(Role.STUDENT));
        }
        List<UUID> students = new ArrayList<>();
        for (int i = 0; i < PARALLEL_REQUESTS; i++) {
            students.add(support.user(Role.STUDENT));
        }

        CountDownLatch start = new CountDownLatch(1);
        List<Callable<Integer>> calls = students.stream().<Callable<Integer>>map(studentId -> () -> {
            start.await();
            return mockMvc.perform(support.postJson("/api/v1/groups/" + groupId + "/enrollments", admin,
                    Map.of("studentId", studentId))).andReturn().getResponse().getStatus();
        }).toList();
        List<Integer> statuses = new ArrayList<>();
        try (ExecutorService pool = Executors.newFixedThreadPool(PARALLEL_REQUESTS)) {
            List<Future<Integer>> futures = calls.stream().map(pool::submit).toList();
            start.countDown();
            for (Future<Integer> future : futures) {
                statuses.add(future.get());
            }
        }

        assertThat(statuses).filteredOn(s -> s == 201).hasSize(1);
        assertThat(statuses).filteredOn(s -> s == 409).hasSize(PARALLEL_REQUESTS - 1);
        assertThat(groups.currentEnrolledCount(groupId)).isEqualTo(CAPACITY);
        assertThat(enrollments.findStudentIds(groupId, List.of(EnrollmentStatus.ACTIVE))).hasSize(CAPACITY);
    }
}
