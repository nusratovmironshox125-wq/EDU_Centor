package uz.educentor.common.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.context.annotation.Bean;
import uz.educentor.common.messaging.EventEnvelopeReader;
import uz.educentor.common.messaging.IdempotentConsumer;
import uz.educentor.common.replica.ParentChildRepository;
import uz.educentor.common.replica.UserEventsListener;
import uz.educentor.common.replica.UserProfileRepository;
import uz.educentor.common.replica.UserReplicaService;

import java.time.Clock;

/**
 * User replica ({@code user_profiles}, {@code parent_children}) for services that set
 * {@code educentor.replica.users=true} and have those tables in their schema.
 */
@AutoConfiguration(
        after = CommonPersistenceAutoConfiguration.class,
        before = {HibernateJpaAutoConfiguration.class, JpaRepositoriesAutoConfiguration.class})
@ConditionalOnProperty(prefix = "educentor.replica", name = "users", havingValue = "true")
@AutoConfigurationPackage(basePackages = "uz.educentor.common.replica")
public class CommonReplicaAutoConfiguration {

    @Bean
    public UserReplicaService userReplicaService(UserProfileRepository profiles, ParentChildRepository parentChildren,
                                                 EventEnvelopeReader reader, Clock clock) {
        return new UserReplicaService(profiles, parentChildren, reader, clock);
    }

    @Bean
    public UserEventsListener userEventsListener(EventEnvelopeReader reader, IdempotentConsumer idempotentConsumer,
                                                 UserReplicaService replica) {
        return new UserEventsListener(reader, idempotentConsumer, replica);
    }
}
