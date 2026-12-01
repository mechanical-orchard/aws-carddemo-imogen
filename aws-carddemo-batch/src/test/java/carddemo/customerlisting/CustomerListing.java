package carddemo.customerlisting;

import carddemo.programs.RunResult;
import java.util.List;

/**
 * One run of CBCUS01C, which prints every customer of the customer file between a start line and
 * an end line.
 *
 * @param returnCode the program's return code; 0 means it finished normally
 * @param printedLines the lines it printed, in order
 */
record CustomerListing(int returnCode, List<String> printedLines) {

  /** The first line of every run. */
  static final String START = "START OF EXECUTION OF PROGRAM CBCUS01C";

  /** The last line of a run that read the whole customer file. */
  static final String END = "END OF EXECUTION OF PROGRAM CBCUS01C";

  static CustomerListing of(RunResult run) {
    return new CustomerListing(run.returnCode(), run.printedLines());
  }

  /**
   * The lines printed after the start line and before the end line, which are the customers; up to
   * the last line printed when there is no end line.
   */
  List<String> customerLines() {
    int from = printedLines.indexOf(START) + 1;
    int to = printedLines.indexOf(END);
    return printedLines.subList(from, to < from ? printedLines.size() : to);
  }
}
