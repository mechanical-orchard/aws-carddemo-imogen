package carddemo.crossreferencelisting;

import static carddemo.batch.Console.print;
import static carddemo.batch.Console.printEndOf;
import static carddemo.batch.Console.printStartOf;
import static carddemo.batch.FileStatus.FILE_NOT_FOUND;
import static carddemo.batch.FileStatus.UNSPECIFIED_ERROR;

import carddemo.batch.Stop;
import carddemo.records.CardCrossReference;

/**
 * What the cross-reference listing shows the operator: its start and end lines, each
 * cross-reference, and the reasons it stops with.
 */
final class OperatorConsole {

  // The program the step replaces, which its start and end lines name.
  private static final String PROGRAM = "CBACT03C";

  private OperatorConsole() {}

  static void printStart() {
    printStartOf(PROGRAM);
  }

  static void printEnd() {
    printEndOf(PROGRAM);
  }

  /**
   * Prints the cross-reference's whole record as read, then the same line again: the original
   * prints every cross-reference twice. A record that is not 50 bytes long prints at its own
   * length.
   */
  static void printCrossReferenceTwice(CardCrossReference crossReference) {
    String line = crossReference.recordText();
    print(line);
    print(line);
  }

  /**
   * Why the listing stops before its end, with the line and the file status the operator sees for
   * each: 35 for any failure to open and, for any failed read, 12, the program's own code for an
   * error. Every reason ends the run with abend code 999 and writes nothing on the error stream.
   */
  static final class StopReason {
    static final Stop CROSS_REFERENCES_NOT_OPENED =
        Stop.reporting("ERROR OPENING XREFFILE", FILE_NOT_FOUND).withoutErrorStreamLine();
    static final Stop CROSS_REFERENCE_NOT_READ =
        Stop.reporting("ERROR READING XREFFILE", UNSPECIFIED_ERROR).withoutErrorStreamLine();

    private StopReason() {}
  }
}
