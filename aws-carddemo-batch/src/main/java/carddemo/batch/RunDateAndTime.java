package carddemo.batch;

/**
 * The date and time of a run as the operator sees them, taken once at the start. From
 * 20240115100000 they are 2024-01-15 and 10:00:00.
 */
public record RunDateAndTime(String date, String time) {

  /**
   * The date and time in the run's date-and-time text, which begins YYYYMMDDHHMMSS. Its
   * characters are rearranged, not parsed, so nothing checks them. Anything after the seconds is
   * ignored, and a text shorter than fourteen characters fails with
   * StringIndexOutOfBoundsException.
   */
  public static RunDateAndTime from(String currentDate) {
    String date = currentDate.substring(0, 4) + "-" + currentDate.substring(4, 6) + "-"
        + currentDate.substring(6, 8);
    String time = currentDate.substring(8, 10) + ":" + currentDate.substring(10, 12) + ":"
        + currentDate.substring(12, 14);
    return new RunDateAndTime(date, time);
  }
}
