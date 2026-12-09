package uz.educentor.common.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigurationPackage;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.data.jpa.JpaRepositoriesAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import uz.educentor.common.groupreplica.GroupAccessGuard;
import uz.educentor.common.groupreplica.GroupEventsListener;
import uz.educentor.common.groupreplica.GroupRefRepository;
import uz.educentor.common.groupreplica.GroupReplicaService;
import uz.educentor.common.groupreplica.GroupStudentRepository;
import uz.educentor.common.messaging.EventEnvelopeReader;
import uz.educentor.common.messaging.IdempotentConsumer;
import uz.educentor.common.replica.UserDirectory;
import uz.educentor.common.security.CurrentUserProvider;

import java.time.Clock;

/**
 * Group replica ({@code group_refs}, {@code group_students}) for services that set
 * {@code educentor.replica.groups=true}. Needs the user replica as well.
 */
@AutoConfiguration(
        after = {CommonPersistenceAutoConfiguration.class, CommonReplicaAutoConfiguration.class},
        before = {HibernateJpaAutoConfiguration.class, JpaRepositoriesAutoConfiguration.class})
@ConditionalOnProperty(prefix = "educentor.replica", name = "groups", havingValue = "true")
@AutoConfigurationPackage(basePackages = "uz.educentor.common.groupreplica")
public class CommonGroupReplicaAutoConfiguration {

    @Bean
    public GroupReplicaService groupReplicaService(GroupRefRepository groups, GroupStudentRepository students,
                                                   EventEnvelopeReader reader, Clock clock,
                                                   ApplicationEventPublisher applicationEvents) {
        return new GroupReplicaService(groups, students, reader, clock, applicationEvents);
    }

    @Bean
    public GroupEventsListener groupEventsListener(EventEnvelopeReader reader, IdempotentConsumer idempotentConsumer,
                                                   GroupReplicaService replica) {
        return new GroupEventsListener(reader, idempotentConsumer, replica);
    }

    @Bean
    public GroupAccessGuard groupAccessGuard(CurrentUserProvider currentUser, GroupReplicaService groups,
                                             UserDirectory users) {
        return new GroupAccessGuard(currentUser, groups, users);
    }
}
