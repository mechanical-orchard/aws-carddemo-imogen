package carddemo.batch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import carddemo.jobs.FixedClock;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.TimeZone;
import org.junit.jupiter.api.Test;

/** The current date a program gets: from the CURRENT_DATE parameter, or from the clock. */
class CurrentDateTest {

    private static ProgramContext launchedWith(String currentDate) {
        ProgramContext ctx = mock(ProgramContext.class);
        when(ctx.parameter("CURRENT_DATE")).thenReturn(currentDate);
        return ctx;
    }

    /** A supplied date is UTC to the second: hundredths "00" and offset "+0000" complete it. */
    @Test
    void suppliedDateIsCompletedWithZeroHundredthsAndUtcOffset() {
        assertThat(CurrentDate.of(launchedWith("20240115100000"), Clock.systemDefaultZone()))
                .isEqualTo("2024011510000000+0000");
    }

    /** Without one, the clock gives local date and time, hundredths and offset from UTC. */
    @Test
    void clockGivesLocalTimeHundredthsAndOffset() {
        assertThat(CurrentDate.of(launchedWith(null), FixedClock.CLOCK))
                .isEqualTo("2031030909253647-0500");
    }

    /** The system clock is read in the machine's time zone. */
    @Test
    void systemClockIsReadInTheMachineTimeZone() {
        ZoneId zone = ZoneId.of("Asia/Kolkata");
        TimeZone machineZone = TimeZone.getDefault();
        TimeZone.setDefault(TimeZone.getTimeZone(zone));
        try {
            LocalDateTime before = LocalDateTime.now(zone).truncatedTo(ChronoUnit.SECONDS);
            String currentDate = CurrentDate.of(launchedWith(null), Clock.systemDefaultZone());
            LocalDateTime after = LocalDateTime.now(zone);

            assertThat(currentDate).hasSize(21).endsWith("+0530");
            assertThat(LocalDateTime.parse(currentDate.substring(0, 14),
                            DateTimeFormatter.ofPattern("yyyyMMddHHmmss")))
                    .isBetween(before, after);
        } finally {
            TimeZone.setDefault(machineZone);
        }
    }
}
