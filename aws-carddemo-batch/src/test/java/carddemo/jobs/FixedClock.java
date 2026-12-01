package carddemo.jobs;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

/**
 * The clock a test gives a program that is launched without a CURRENT_DATE, so the date and
 * time the program stamps can be checked exactly.
 *
 * <p>It stands at 09:25:36.47 on 9 March 2031, local time, in a zone five hours behind UTC. The
 * zone is not UTC and the hundredths are not zero, so a program that ignored either would write
 * something else.
 */
public final class FixedClock implements AutoCloseable {

    public static final Clock CLOCK =
            Clock.fixed(Instant.parse("2031-03-09T14:25:36.470Z"), ZoneId.of("America/Bogota"));

    private FixedClock() {
        TestClock.use(CLOCK);
    }

    /** Puts the fixed clock in place of the system clock until it is closed. */
    public static FixedClock inPlace() {
        return new FixedClock();
    }

    @Override
    public void close() {
        TestClock.use(null);
    }
}
