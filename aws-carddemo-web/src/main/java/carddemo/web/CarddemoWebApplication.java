package carddemo.web;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/** The CardDemo online screens as a web application. */
@SpringBootApplication
public class CarddemoWebApplication {

    public static void main(String[] args) {
        SpringApplication.run(CarddemoWebApplication.class, args);
    }

    /**
     * The clock every screen takes the current date and time from. Setting {@code
     * carddemo.clock.fixed-instant} (an ISO-8601 instant, read as UTC) pins it, which tests use to
     * get the same header date and time on every run.
     */
    @Bean
    Clock clock(@Value("${carddemo.clock.fixed-instant:}") String fixedInstant) {
        if (fixedInstant.isBlank()) {
            return Clock.systemDefaultZone();
        }
        return Clock.fixed(Instant.parse(fixedInstant), ZoneOffset.UTC);
    }
}
