package carddemo.batch;

import com.mechanicalorchard.imogen.runtime.AbendException;
import java.util.List;
import java.util.OptionalInt;

/**
 * One reason a program stops: the lines it prints for the operator, and how the run then ends.
 * A stop ends the run with an abend code, announced by a line on the error stream unless the stop
 * is made {@link #withoutErrorStreamLine}.
 */
public final class Stop {

  /** The line most programs print last before they stop. */
  public static final String ABENDING_LINE = "ABENDING PROGRAM";

  // CEE3ABD is the mainframe service the original programs call to end a run abnormally. This
  // line reports that call and its code on the error stream.
  private static final String ERROR_STREAM_LINE = "CEE3ABD: abend code ";

  private final List<String> lines;
  private final int returnCode;
  private final OptionalInt announcedAbendCode;
  private final String exceptionMessage;

  private Stop(
      List<String> lines, int returnCode, OptionalInt announcedAbendCode, String exceptionMessage) {
    this.lines = lines;
    this.returnCode = returnCode;
    this.announcedAbendCode = announcedAbendCode;
    this.exceptionMessage = exceptionMessage;
  }

  /**
   * A stop that prints the report most programs stop with (the line that says what went wrong, the
   * file status and {@code ABENDING PROGRAM}), then ends the run with abend code 999. Each stop
   * carries the file status it prints.
   */
  public static Stop reporting(String message, FileStatus status) {
    return printing(Abend.ERROR_CODE, message, status.reportLine(), ABENDING_LINE);
  }

  /** A stop that prints the lines given, in order, then ends the run with the abend code. */
  public static Stop printing(int abendCode, String... lines) {
    return new Stop(List.of(lines), Abend.returnCodeAfter(abendCode), OptionalInt.of(abendCode),
        "abend " + abendCode);
  }

  /** This stop, leaving the same return code but writing nothing on the error stream. */
  public Stop withoutErrorStreamLine() {
    return new Stop(lines, returnCode, OptionalInt.empty(), exceptionMessage);
  }

  /**
   * This stop, with its exception carrying the message given where it would say {@code abend} and
   * the code. The message is not among the lines the stop prints.
   */
  public Stop withExceptionMessage(String message) {
    return new Stop(lines, returnCode, announcedAbendCode, message);
  }

  /**
   * Prints why the program stops and ends it abnormally. Calling it writes at once; it returns the
   * exception for the caller to throw.
   */
  public AbendException reportAndAbend() {
    lines.forEach(Console::print);
    announcedAbendCode.ifPresent(code -> System.err.println(ERROR_STREAM_LINE + code));
    return new AbendException(exceptionMessage, returnCode);
  }
}
