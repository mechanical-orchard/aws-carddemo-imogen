package carddemo.batch;

import java.util.Locale;

/**
 * The operator's console: where every line a program prints for the operator goes, and the forms
 * of line that several programs share.
 */
public final class Console {

  private Console() {}

  public static void print(String line) {
    System.out.println(line);
  }

  /** Prints the line most programs begin with, which names the program the step replaces. */
  public static void printStartOf(String program) {
    print("START OF EXECUTION OF PROGRAM " + program);
  }

  /** Prints the line most programs end with, which names the program the step replaces. */
  public static void printEndOf(String program) {
    print("END OF EXECUTION OF PROGRAM " + program);
  }

  /** A count as the totals show it: nine digits with leading zeros, or more for a larger count. */
  public static String nineDigits(long count) {
    return String.format(Locale.ROOT, "%09d", count);
  }
}
