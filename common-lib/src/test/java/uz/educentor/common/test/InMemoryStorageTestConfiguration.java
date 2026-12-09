package uz.educentor.common.test;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import uz.educentor.common.storage.InMemoryFileStorage;

/**
 * Replaces MinIO with an in-memory store in service integration tests.
 */
@TestConfiguration(proxyBeanMethods = false)
public class InMemoryStorageTestConfiguration {

    @Bean
    @Primary
    public InMemoryFileStorage inMemoryFileStorage() {
        return new InMemoryFileStorage();
    }
}
