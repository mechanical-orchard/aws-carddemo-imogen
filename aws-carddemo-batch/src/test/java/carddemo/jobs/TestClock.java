package carddemo.jobs;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

/**
 * The clock a job test gives the application in place of its own. It reads whichever clock a
 * test has put in place, and the system clock when none is, so a test can change the time the
 * programs see after the application has started.
 *
 * <p>A test class imports {@link AsApplicationClock} to have the application use it.
 */
public final class TestClock extends Clock {

    private static volatile Clock inPlace;

    /** Puts a clock in place of the system clock; null restores the system clock. */
    public static void use(Clock replacement) {
        inPlace = replacement;
    }

    private static Clock current() {
        Clock replacement = inPlace;
        return replacement != null ? replacement : Clock.systemDefaultZone();
    }

    @Override
    public ZoneId getZone() {
        return current().getZone();
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return current().withZone(zone);
    }

    @Override
    public Instant instant() {
        return current().instant();
    }

    /** Makes the test clock the one the application hands to its programs. */
    @TestConfiguration
    public static class AsApplicationClock {

        @Bean
        @Primary
        Clock testClock() {
            return new TestClock();
        }
    }
}
