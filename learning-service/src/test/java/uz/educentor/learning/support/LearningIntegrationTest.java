package uz.educentor.learning.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import uz.educentor.common.groupreplica.GroupReplicaService;
import uz.educentor.common.messaging.IdempotentConsumer;
import uz.educentor.common.replica.UserReplicaService;
import uz.educentor.common.security.JwtTokenService;
import uz.educentor.common.test.ServiceIntegrationTest;

/**
 * Base for learning-service integration tests. The quiz scheduler is off; tests call the service directly.
 */
@ServiceIntegrationTest
@AutoConfigureMockMvc
@TestPropertySource(properties = "educentor.learning.quiz-auto-submit-enabled=false")
public abstract class LearningIntegrationTest {

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    protected ObjectMapper objectMapper;
    @Autowired
    private JwtTokenService tokens;
    @Autowired
    private IdempotentConsumer consumer;
    @Autowired
    private UserReplicaService users;
    @Autowired
    private GroupReplicaService groups;

    protected LearningTestSupport support;

    @BeforeEach
    void setUpSupport() {
        support = new LearningTestSupport(mockMvc, objectMapper, tokens, consumer, users, groups);
    }
}
