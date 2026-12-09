package uz.educentor.notification;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import uz.educentor.common.messaging.EventPublisher;
import uz.educentor.common.test.ServiceIntegrationTest;

import static org.assertj.core.api.Assertions.assertThat;

@ServiceIntegrationTest
class NotificationServiceApplicationTests {

    @Autowired
    private ApplicationContext context;

    @Test
    void contextLoads_withMigratedDatabase_hasOutboxPublisher() {
        assertThat(context.getBean(EventPublisher.class)).isNotNull();
    }
}
