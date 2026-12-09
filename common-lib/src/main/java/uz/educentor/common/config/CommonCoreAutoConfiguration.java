package uz.educentor.common.config;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import uz.educentor.common.api.ResponseFactory;

import java.time.Clock;

/**
 * Beans every service needs: a {@link Clock} (replace with {@code Clock.fixed} in tests) and the response factory.
 */
@AutoConfiguration
public class CommonCoreAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    @ConditionalOnMissingBean
    public ResponseFactory responseFactory(Clock clock) {
        return new ResponseFactory(clock);
    }
}
