package uz.educentor.insight;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import uz.educentor.common.groupreplica.GroupReplicaService;
import uz.educentor.common.messaging.IdempotentConsumer;
import uz.educentor.common.replica.UserReplicaService;
import uz.educentor.common.security.JwtTokenService;
import uz.educentor.common.security.Role;
import uz.educentor.common.test.ServiceIntegrationTest;
import uz.educentor.insight.messaging.InsightEventHandler;
import uz.educentor.insight.support.InsightFixtures;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * A local run without Docker has no Redis: dashboards must still open, built from the database each time.
 * Redis points at a closed port here.
 */
@ServiceIntegrationTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "spring.data.redis.host=localhost",
        "spring.data.redis.port=1",
        "spring.data.redis.timeout=500ms",
        "spring.data.redis.connect-timeout=500ms",
        "educentor.insight.risk-enabled=false"
})
class DashboardWithoutRedisIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JwtTokenService tokens;
    @Autowired
    private IdempotentConsumer consumer;
    @Autowired
    private UserReplicaService users;
    @Autowired
    private GroupReplicaService groups;
    @Autowired
    private InsightEventHandler handler;

    @Test
    void adminDashboard_redisDown_isBuiltFromDatabase() throws Exception {
        InsightFixtures fx = fixtures();
        UUID admin = fx.user(Role.ADMIN);

        for (int call = 0; call < 2; call++) {
            mockMvc.perform(get("/api/v1/dashboard/admin")
                            .header(HttpHeaders.AUTHORIZATION, fx.bearer(admin, Role.ADMIN)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.activeGroups").exists());
        }
    }

    /** Clearing the dashboard caches after a change must not fail the request (dev-seeder's last step). */
    @Test
    void riskRecalculation_redisDown_succeeds() throws Exception {
        InsightFixtures fx = fixtures();
        UUID admin = fx.user(Role.ADMIN);

        mockMvc.perform(post("/api/v1/risk/recalculate")
                        .header(HttpHeaders.AUTHORIZATION, fx.bearer(admin, Role.ADMIN)))
                .andExpect(status().isOk());
    }

    private InsightFixtures fixtures() {
        return new InsightFixtures(objectMapper, tokens, consumer, users, groups, handler);
    }
}
