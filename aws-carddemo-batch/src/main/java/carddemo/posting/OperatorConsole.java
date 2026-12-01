package carddemo.posting;

import static carddemo.batch.Console.nineDigits;
import static carddemo.batch.Console.print;
import static carddemo.batch.Console.printEndOf;
import static carddemo.batch.Console.printStartOf;
import static carddemo.batch.FileStatus.DUPLICATE_KEY;
import static carddemo.batch.FileStatus.FILE_NOT_FOUND;
import static carddemo.batch.FileStatus.IO_ERROR;

import carddemo.batch.Stop;
import carddemo.records.CategoryBalanceKey;

/**
 * What a posting run shows the operator: every line it prints, and the reasons it stops with.
 */
final class OperatorConsole {

  // The program the step replaces, which its start and end lines name.
  private static final String PROGRAM = "CBTRN02C";

  private OperatorConsole() {}

  static void printStart() {
    printStartOf(PROGRAM);
  }

  static void printEnd() {
    printEndOf(PROGRAM);
  }

  /** Prints that the account has no balance in the category yet, so one is made under the key. */
  static void printCategoryBalanceNotFound(CategoryBalanceKey key) {
    // The original's words, in mixed case and naming the file by its short name.
    print("TCATBAL record not found for key : " + key.text() + ".. Creating.");
  }

  /** Prints how many transactions the run processed and how many it rejected. */
  static void printTotals(PostingTotals totals) {
    print("TRANSACTIONS PROCESSED :" + nineDigits(totals.processed()));
    print("TRANSACTIONS REJECTED  :" + nineDigits(totals.rejected()));
  }

  /**
   * Why a posting run stops before its end, with the line and the file status the operator sees
   * for each: 35 for any failure to open, 30 for any failed read or write, and 22, a transaction
   * id already on file, for any failed write to the transaction file. Every reason ends the run
   * with abend code 999.
   */
  static final class StopReason {
    static final Stop DAILY_TRANSACTIONS_NOT_OPENED =
        Stop.reporting("ERROR OPENING DALYTRAN", FILE_NOT_FOUND);
    static final Stop CARD_CROSS_REFERENCE_NOT_OPENED =
        Stop.reporting("ERROR OPENING CROSS REF FILE", FILE_NOT_FOUND);
    static final Stop ACCOUNTS_NOT_OPENED =
        Stop.reporting("ERROR OPENING ACCOUNT MASTER FILE", FILE_NOT_FOUND);
    static final Stop CATEGORY_BALANCES_NOT_OPENED =
        Stop.reporting("ERROR OPENING TRANSACTION BALANCE FILE", FILE_NOT_FOUND);
    static final Stop DAILY_TRANSACTION_NOT_READ =
        Stop.reporting("ERROR READING DALYTRAN FILE", IO_ERROR);
    static final Stop CARD_NOT_READ = Stop.reporting("ERROR READING XREF FILE", IO_ERROR);
    static final Stop ACCOUNT_NOT_READ = Stop.reporting("ERROR READING ACCOUNT FILE", IO_ERROR);
    static final Stop CATEGORY_BALANCE_NOT_READ =
        Stop.reporting("ERROR READING TRANSACTION BALANCE FILE", IO_ERROR);
    static final Stop CATEGORY_BALANCE_NOT_WRITTEN =
        Stop.reporting("ERROR WRITING TRANSACTION BALANCE FILE", IO_ERROR);
    static final Stop CATEGORY_BALANCE_NOT_REWRITTEN =
        Stop.reporting("ERROR REWRITING TRANSACTION BALANCE FILE", IO_ERROR);
    static final Stop POSTED_TRANSACTION_NOT_WRITTEN =
        Stop.reporting("ERROR WRITING TO TRANSACTION FILE", DUPLICATE_KEY);
    static final Stop REJECT_NOT_WRITTEN =
        Stop.reporting("ERROR WRITING TO REJECTS FILE", IO_ERROR);

    private StopReason() {}
  }
}
