package carddemo.batch;

import java.time.Clock;
import org.springframework.context.annotation.Bean;

/**
 * The clock a run reads the date and time from: the machine's, in its own time zone. A job
 * definition whose steps stamp what they write imports this and hands the clock to those steps.
 */
public final class RunClock {

  @Bean
  Clock clock() {
    return Clock.systemDefaultZone();
  }
}
