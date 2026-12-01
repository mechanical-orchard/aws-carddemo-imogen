package carddemo.transactionreport;

import static carddemo.batch.Console.print;
import static carddemo.batch.Console.printEndOf;
import static carddemo.batch.Console.printStartOf;
import static carddemo.batch.FileStatus.FILE_NOT_FOUND;
import static carddemo.batch.FileStatus.IO_ERROR;
import static carddemo.batch.FileStatus.RECORD_NOT_FOUND;

import carddemo.batch.Stop;
import carddemo.records.Transaction;

/**
 * What a report run shows the operator: every line it prints, and the reasons it stops with.
 */
final class OperatorConsole {

  // The program the step replaces, which its start and end lines name.
  private static final String PROGRAM = "CBTRN03C";

  private OperatorConsole() {}

  static void printStart() {
    printStartOf(PROGRAM);
  }

  static void printEnd() {
    printEndOf(PROGRAM);
  }

  static void printReportingPeriod(ReportingPeriod period) {
    print("Reporting from " + period.startDate() + " to " + period.endDate());
  }

  /** Prints a transaction as it was read: its whole record, as text. */
  static void printTransaction(Transaction transaction) {
    print(transaction.fullLengthRecordText());
  }

  /**
   * Prints the two lines the original prints before its closing totals, named after its own
   * fields: the last transaction's amount and the page total so far, each as its stored digits,
   * with the sign carried in the last one. 100.00 shows as 0000001000{ and -50.00 as 0000000500}.
   */
  static void printClosingAmounts(Transaction last, ReportTotal pageTotal) {
    print("TRAN-AMT " + last.amountAsStored());
    // The original prints no space between this label and the digits.
    print("WS-PAGE-TOTAL" + pageTotal.amountAsStored());
  }

  /**
   * Why a report run stops: on a file it cannot open or write, or on a transaction whose card,
   * type, or type and category is not on file, in which case the line names the key looked up.
   * Each reason carries a file status: 35 for a failure to open, 30 for a failed write, 23 for a
   * key not on file. Every reason ends the run with abend code 999.
   */
  static final class StopReason {
    static final Stop TRANSACTIONS_NOT_OPENED =
        Stop.reporting("ERROR OPENING TRANFILE", FILE_NOT_FOUND);
    static final Stop CARD_CROSS_REFERENCE_NOT_OPENED =
        Stop.reporting("ERROR OPENING CROSS REF FILE", FILE_NOT_FOUND);
    static final Stop TRANSACTION_TYPES_NOT_OPENED =
        Stop.reporting("ERROR OPENING TRANSACTION TYPE FILE", FILE_NOT_FOUND);
    static final Stop TRANSACTION_CATEGORIES_NOT_OPENED =
        Stop.reporting("ERROR OPENING TRANSACTION CATG FILE", FILE_NOT_FOUND);
    static final Stop DATE_PARAMETERS_NOT_OPENED =
        Stop.reporting("ERROR OPENING DATE PARM FILE", FILE_NOT_FOUND);
    static final Stop REPORT_NOT_WRITTEN = Stop.reporting("ERROR WRITING REPTFILE", IO_ERROR);

    static Stop cardNotOnFile(String cardNumber) {
      return notOnFile("INVALID CARD NUMBER : " + cardNumber);
    }

    static Stop transactionTypeNotOnFile(String code) {
      return notOnFile("INVALID TRANSACTION TYPE : " + code);
    }

    static Stop categoryNotOnFile(String key) {
      return notOnFile("INVALID TRAN CATG KEY : " + key);
    }

    // A read that fails is reported in the same words as a key that is not on file.
    private static Stop notOnFile(String message) {
      return Stop.reporting(message, RECORD_NOT_FOUND);
    }

    private StopReason() {}
  }
}
