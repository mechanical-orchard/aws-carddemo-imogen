package carddemo.dataexport;

import static carddemo.batch.Console.nineDigits;
import static carddemo.batch.Console.print;

import carddemo.batch.Abend;
import carddemo.batch.RunDateAndTime;
import carddemo.batch.Stop;
import carddemo.records.RecordKind;

/**
 * What an export run shows the operator: every line it prints, and how it reports a file it cannot
 * open, read or write before it stops.
 */
final class OperatorConsole {

  // Every line but the ERROR lines begins with the program's name.
  private static final String PREFIX = "CBEXPORT: ";
  private static final String EXPORT_FILE_NAME = "EXPORT-OUTPUT";

  private OperatorConsole() {}

  static void printStart() {
    print(PREFIX + "Starting Customer Data Export");
  }

  static void printExportDateAndTime(RunDateAndTime dateAndTime) {
    print(PREFIX + "Export Date: " + dateAndTime.date());
    print(PREFIX + "Export Time: " + dateAndTime.time());
  }

  static void printProcessing(RecordKind kind) {
    print(PREFIX + "Processing " + namesOf(kind).recordName() + " records");
  }

  static void printExported(RecordKind kind, long count) {
    print(PREFIX + namesOf(kind).exportedName() + " exported: " + nineDigits(count));
  }

  /**
   * Prints that the export is complete, then each kind's count and the total. The totals name
   * the kinds in other words than the section lines: card cross-references are "XRefs".
   */
  static void printCompleted(ExportCounts counts) {
    print(PREFIX + "Export completed");
    for (RecordKind kind : RecordKind.values()) {
      print(PREFIX + namesOf(kind).totalsName() + " Exported: " + nineDigits(counts.written(kind)));
    }
    print(PREFIX + "Total Records Exported: " + nineDigits(counts.total()));
  }

  /** How the lines name a kind of record: its file, and the kind in each kind of line. */
  private record Names(
      String fileName, String recordName, String exportedName, String totalsName) {}

  private static Names namesOf(RecordKind kind) {
    return switch (kind) {
      case CUSTOMER -> new Names("CUSTOMER-INPUT", "customer", "Customers", "Customers");
      case ACCOUNT -> new Names("ACCOUNT-INPUT", "account", "Accounts", "Accounts");
      case CARD_CROSS_REFERENCE ->
          new Names("XREF-INPUT", "cross-reference", "Cross-references", "XRefs");
      case TRANSACTION ->
          new Names("TRANSACTION-INPUT", "transaction", "Transactions", "Transactions");
      case CARD -> new Names("CARD-INPUT", "card", "Cards", "Cards");
    };
  }

  /**
   * Why an export run stops: the line that says which file could not be opened, read or written.
   * A failure to open a file is reported as status 35, file not found, and a failed read or write
   * with the word ERROR in place of a status.
   * Every reason prints its line, then that the program is abending, ends the run with abend
   * code 0 and writes nothing on the error stream.
   */
  static final class StopReason {
    static final Stop EXPORT_NOT_OPENED = stop(cannotOpen(EXPORT_FILE_NAME));
    // The line does not say which kind was being written.
    static final Stop EXPORT_RECORD_NOT_WRITTEN =
        stop("ERROR: Writing export record, Status: ERROR");

    static Stop notOpened(RecordKind kind) {
      return stop(cannotOpen(namesOf(kind).fileName()));
    }

    /** A failed start or read of the kind's file. */
    static Stop notRead(RecordKind kind) {
      return stop("ERROR: Reading " + namesOf(kind).fileName() + ", Status: ERROR");
    }

    private static String cannotOpen(String fileName) {
      return "ERROR: Cannot open " + fileName + ", Status: 35";
    }

    // The exception carries the line.
    private static Stop stop(String line) {
      return Stop.printing(Abend.NO_CODE, line, PREFIX + Stop.ABENDING_LINE)
          .withoutErrorStreamLine()
          .withExceptionMessage(line);
    }

    private StopReason() {}
  }
}
