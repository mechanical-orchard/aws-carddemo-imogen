package carddemo.interest;

import static carddemo.batch.Console.print;
import static carddemo.batch.Console.printEndOf;
import static carddemo.batch.Console.printStartOf;
import static carddemo.batch.FileStatus.DUPLICATE_ALTERNATE_KEY;
import static carddemo.batch.FileStatus.FILE_NOT_FOUND;
import static carddemo.batch.FileStatus.IO_ERROR;
import static carddemo.batch.FileStatus.RECORD_NOT_FOUND;

import carddemo.batch.Abend;
import carddemo.batch.Stop;
import carddemo.records.AccountNumber;
import carddemo.records.CategoryBalance;

/**
 * What an interest run shows the operator: every line it prints, and the reasons it stops with.
 */
final class OperatorConsole {

  // The program the step replaces, which its start and end lines name.
  private static final String PROGRAM = "CBACT04C";

  private OperatorConsole() {}

  static void printStart() {
    printStartOf(PROGRAM);
  }

  static void printEnd() {
    printEndOf(PROGRAM);
  }

  /** Prints a category balance as it was read: its whole record, decoded as text. */
  static void printBalance(CategoryBalance balance) {
    print(balance.recordText());
  }

  static void printGroupHasNoRate() {
    print("DISCLOSURE GROUP RECORD MISSING");
    print("TRY WITH DEFAULT GROUP CODE");
  }

  static void printAccountNotFound(AccountNumber number) {
    print("ACCOUNT NOT FOUND: " + number.value());
  }

  /**
   * Why an interest run stops before its end, with the line and the file status the operator sees
   * for each: 35 for any failure to open, 30 for any failed read or write, 23 for a missing record
   * and 02 for a second card. Every reason ends the run with abend code 999.
   */
  static final class StopReason {
    static final Stop CATEGORY_BALANCES_NOT_OPENED =
        Stop.reporting("ERROR OPENING TRANSACTION CATEGORY BALANCE", FILE_NOT_FOUND);
    // The original glues the file status to the words.
    static final Stop CARD_CROSS_REFERENCE_NOT_OPENED =
        Stop.reporting("ERROR OPENING CROSS REF FILE35", FILE_NOT_FOUND);
    // The original names the wrong file here.
    static final Stop DISCLOSURE_GROUPS_NOT_OPENED =
        Stop.reporting("ERROR OPENING DALY REJECTS FILE", FILE_NOT_FOUND);
    static final Stop ACCOUNTS_NOT_OPENED =
        Stop.reporting("ERROR OPENING ACCOUNT MASTER FILE", FILE_NOT_FOUND);
    static final Stop INTEREST_TRANSACTIONS_NOT_OPENED =
        Stop.reporting("ERROR OPENING TRANSACTION FILE", FILE_NOT_FOUND);
    static final Stop CATEGORY_BALANCE_NOT_READ =
        Stop.reporting("ERROR READING TRANSACTION CATEGORY FILE", IO_ERROR);
    static final Stop ACCOUNT_NOT_READ = Stop.reporting("ERROR READING ACCOUNT FILE", IO_ERROR);
    static final Stop ACCOUNT_NOT_FOUND =
        Stop.reporting("ERROR READING ACCOUNT FILE", RECORD_NOT_FOUND);
    static final Stop ACCOUNT_NOT_REWRITTEN =
        Stop.reporting("ERROR RE-WRITING ACCOUNT FILE", IO_ERROR);
    static final Stop CARD_NOT_READ = Stop.reporting("ERROR READING XREF FILE", IO_ERROR);
    static final Stop CARD_NOT_FOUND = Stop.reporting("ERROR READING XREF FILE", RECORD_NOT_FOUND);
    static final Stop SECOND_CARD_FOUND =
        Stop.reporting("ERROR READING XREF FILE", DUPLICATE_ALTERNATE_KEY);
    static final Stop RATE_NOT_READ =
        Stop.reporting("ERROR READING DISCLOSURE GROUP FILE", IO_ERROR);
    static final Stop DEFAULT_RATE_NOT_READ =
        Stop.reporting("ERROR READING DEFAULT DISCLOSURE GROUP", IO_ERROR);
    static final Stop DEFAULT_RATE_NOT_FOUND =
        Stop.reporting("ERROR READING DEFAULT DISCLOSURE GROUP", RECORD_NOT_FOUND);
    static final Stop INTEREST_TRANSACTION_NOT_WRITTEN =
        Stop.reporting("ERROR WRITING TRANSACTION RECORD", IO_ERROR);
    // Not a file error the operator is told about: nothing is printed but the abend line on the
    // error stream.
    static final Stop ACCOUNT_INDEX_NOT_FOUND =
        Stop.printing(Abend.ERROR_CODE).withExceptionMessage("unexpected alternateIndex failure");

    private StopReason() {}
  }
}
