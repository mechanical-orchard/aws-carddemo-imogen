package carddemo.dataimport;

import static carddemo.batch.Console.nineDigits;
import static carddemo.batch.Console.print;

import carddemo.batch.Abend;
import carddemo.batch.RunDateAndTime;
import carddemo.batch.Stop;
import carddemo.records.RecordKind;

/**
 * What an import run shows the operator: every line it prints, and how it reports that the export
 * file cannot be opened before it stops.
 */
final class OperatorConsole {

  // Every line but the ERROR line begins with the program's name.
  private static final String PREFIX = "CBIMPORT: ";
  private static final String ABENDING = PREFIX + Stop.ABENDING_LINE;

  private OperatorConsole() {}

  static void printStart() {
    print(PREFIX + "Starting Customer Data Import");
  }

  static void printImportDateAndTime(RunDateAndTime dateAndTime) {
    print(PREFIX + "Import Date: " + dateAndTime.date());
    print(PREFIX + "Import Time: " + dateAndTime.time());
  }

  /** Prints that the import was validated and no errors were found. */
  static void printValidationPassed() {
    print(PREFIX + "Import validation completed");
    print(PREFIX + "No validation errors detected");
  }

  /**
   * Prints that the import is complete, then the records read, each kind's count, and the
   * unknown records. Those are printed twice, as errors written and as unknown record types:
   * every unknown record is logged in the error file and nothing else is, so the two counts are
   * the same.
   */
  static void printCompleted(ImportCounts counts) {
    print(PREFIX + "Import completed");
    print(PREFIX + "Total Records Read: " + nineDigits(counts.totalRead()));
    for (RecordKind kind : RecordKind.values()) {
      print(PREFIX + totalsName(kind) + " Imported: " + nineDigits(counts.imported(kind)));
    }
    print(PREFIX + "Errors Written: " + nineDigits(counts.unknownRecords()));
    print(PREFIX + "Unknown Record Types: " + nineDigits(counts.unknownRecords()));
  }

  /** How the totals name each kind; card cross-references are "XRefs". */
  private static String totalsName(RecordKind kind) {
    return switch (kind) {
      case CUSTOMER -> "Customers";
      case ACCOUNT -> "Accounts";
      case CARD_CROSS_REFERENCE -> "XRefs";
      case TRANSACTION -> "Transactions";
      case CARD -> "Cards";
    };
  }

  /**
   * Why an import run stops. A failure to open the export file is reported as status 35, file
   * not found. It ends the run with abend code 0 and writes nothing on the error stream.
   */
  static final class StopReason {
    // The exception carries the abending line.
    static final Stop EXPORT_NOT_OPENED =
        Stop.printing(Abend.NO_CODE, "ERROR: Cannot open EXPORT-INPUT, Status: 35", ABENDING)
            .withoutErrorStreamLine()
            .withExceptionMessage(ABENDING);

    private StopReason() {}
  }
}
