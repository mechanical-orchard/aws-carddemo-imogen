package carddemo.batch;

import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.time.Clock;

/**
 * A date and time as records carry it, {@code 2022-07-18-14.03.27.450000}: year to second, then
 * hundredths of a second and four zeros. A job stamps each record it writes with the time read
 * when that record is written, so the stamps of a long run advance.
 */
public record RecordTimestamp(String text) {

  /**
   * The time now, as {@link CurrentDate} gives it ({@code YYYYMMDDHHMMSSCC...}). Its characters
   * are rearranged; nothing is parsed.
   */
  public static RecordTimestamp now(ProgramContext context, Clock clock) {
    String currentDate = CurrentDate.of(context, clock);
    return new RecordTimestamp(currentDate.substring(0, 4) + "-"
        + currentDate.substring(4, 6) + "-"
        + currentDate.substring(6, 8) + "-"
        + currentDate.substring(8, 10) + "."
        + currentDate.substring(10, 12) + "."
        + currentDate.substring(12, 14) + "."
        + currentDate.substring(14, 16) + "0000");
  }
}
