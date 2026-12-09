package uz.educentor.billing.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import uz.educentor.billing.domain.ChargeCalculator;
import uz.educentor.billing.domain.PaymentAllocator;
import uz.educentor.billing.domain.PaymentStatusResolver;

import java.time.Clock;
import java.time.LocalDate;

/**
 * Wires the Spring-free billing domain.
 */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@EnableConfigurationProperties(BillingProperties.class)
public class BillingConfig {

    @Bean
    public ChargeCalculator chargeCalculator() {
        return new ChargeCalculator();
    }

    @Bean
    public PaymentAllocator paymentAllocator() {
        return new PaymentAllocator();
    }

    @Bean
    public PaymentStatusResolver paymentStatusResolver() {
        return new PaymentStatusResolver();
    }

    @Bean
    public BusinessCalendar businessCalendar(Clock clock, BillingProperties properties) {
        return () -> LocalDate.now(clock.withZone(properties.zone()));
    }
}
