package carddemo.batch;

import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.time.Clock;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/**
 * The date and time of a run as it is first read, in 21 characters: {@code YYYYMMDDHHMMSS}, the
 * hundredths of a second, then the offset from UTC, as in {@code 2031030909253647-0500}.
 * {@link RecordTimestamp} and {@link RunDateAndTime} rearrange it for records and for the operator.
 */
public final class CurrentDate {

  /** The job parameter a launcher passes to set the run's date and time. */
  private static final String CURRENT_DATE_PARAMETER = "CURRENT_DATE";

  private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSxx");

  private CurrentDate() {}

  /**
   * The run's date and time. It is the CURRENT_DATE parameter when the launcher passes one that
   * is not blank: fourteen characters are taken as UTC to the second and completed with
   * {@code 00+0000}, and a value of any other length is returned as it is. Otherwise it is the
   * clock's, read now: its local date and time, its hundredths of a second and its offset from
   * UTC.
   */
  public static String of(ProgramContext context, Clock clock) {
    String supplied = context.parameter(CURRENT_DATE_PARAMETER);
    if (supplied != null && !supplied.isBlank()) {
      return supplied.length() == 14 ? supplied + "00+0000" : supplied;
    }
    return ZonedDateTime.now(clock).format(FORMAT);
  }
}
