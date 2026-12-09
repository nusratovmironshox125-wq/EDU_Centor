package uz.educentor.seeder;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Fills a fresh EDU_Centor with demo data (three tracks, teachers, students, parents, lessons, grades, payments
 * and debtors) by calling the services' REST APIs, so every service gets its data the normal way (outbox events).
 * Running it again on seeded data does nothing.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class DevSeederApplication {

    public static void main(String[] args) {
        System.exit(SpringApplication.exit(SpringApplication.run(DevSeederApplication.class, args)));
    }
}
