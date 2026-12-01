package carddemo.crossreferencelisting;

import carddemo.programs.RunResult;
import java.util.List;

/**
 * One run of CBACT03C, which lists the card cross-reference file: its return code and the lines
 * it printed. The program writes no file.
 *
 * @param returnCode the run's return code; 0 means it finished normally
 * @param printedLines the lines printed, in order
 */
record CrossReferenceListing(int returnCode, List<String> printedLines) {

  /** The first line of every run. */
  static final String START = "START OF EXECUTION OF PROGRAM CBACT03C";

  /** The last line of a run that completes. */
  static final String END = "END OF EXECUTION OF PROGRAM CBACT03C";

  static CrossReferenceListing of(RunResult run) {
    return new CrossReferenceListing(run.returnCode(), run.printedLines());
  }
}
