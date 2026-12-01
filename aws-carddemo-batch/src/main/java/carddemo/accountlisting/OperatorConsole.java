package carddemo.accountlisting;

import static carddemo.batch.Console.print;
import static carddemo.batch.Console.printEndOf;
import static carddemo.batch.Console.printStartOf;
import static carddemo.batch.FileStatus.FILE_NOT_FOUND;
import static carddemo.batch.FileStatus.UNSPECIFIED_ERROR;

import carddemo.batch.Stop;
import carddemo.records.Account;

/**
 * What the account listing shows the operator: its start and end lines, each account, and the
 * reasons it stops with.
 */
final class OperatorConsole {

  // The program the step replaces, which its start and end lines name.
  private static final String PROGRAM = "CBACT01C";

  private OperatorConsole() {}

  static void printStart() {
    printStartOf(PROGRAM);
  }

  static void printEnd() {
    printEndOf(PROGRAM);
  }

  /**
   * Prints the account's fields one to a line, each as the record stores it, so an amount shows
   * its sign over-punched on its last digit; a line of dashes ends the list.
   */
  static void printFields(Account account) {
    print("ACCT-ID                 :" + account.number().value());
    print("ACCT-ACTIVE-STATUS      :" + account.activeStatus());
    print("ACCT-CURR-BAL           :" + account.currentBalanceAsStored());
    print("ACCT-CREDIT-LIMIT       :" + account.creditLimitAsStored());
    print("ACCT-CASH-CREDIT-LIMIT  :" + account.cashCreditLimitAsStored());
    print("ACCT-OPEN-DATE          :" + account.openDate());
    // The original misspells EXPIRATION.
    print("ACCT-EXPIRAION-DATE     :" + account.expirationDate());
    print("ACCT-REISSUE-DATE       :" + account.reissueDate());
    print("ACCT-CURR-CYC-CREDIT    :" + account.cycleCreditAsStored());
    print("ACCT-CURR-CYC-DEBIT     :" + account.cycleDebitAsStored());
    print("ACCT-GROUP-ID           :" + account.disclosureGroup());
    print("-------------------------------------------------");
  }

  /** Prints the account's status entry and summary as they are written. */
  static void printStatusAndSummary(AccountStatusEntry statusEntry, AccountSummary summary) {
    print("VBRC-REC1:" + statusEntry.recordText());
    print("VBRC-REC2:" + summary.recordText());
  }

  /** Prints the account's whole record as it was read, the unused bytes at its end included. */
  static void printWholeRecord(Account account) {
    print(account.recordText());
  }

  /**
   * Why the listing stops before its end, with the line and the file status the operator sees for
   * each: 35 for any failure to open and, for any failed read, 12, the program's own code for an
   * error. Every reason ends the run with abend code 999 and writes nothing on the error stream.
   */
  static final class StopReason {
    // This program's exception names no abend code.
    static final Stop ACCOUNTS_NOT_OPENED =
        Stop.reporting("ERROR OPENING ACCTFILE", FILE_NOT_FOUND)
            .withoutErrorStreamLine()
            .withExceptionMessage("abend");
    static final Stop ACCOUNT_NOT_READ =
        Stop.reporting("ERROR READING ACCOUNT FILE", UNSPECIFIED_ERROR)
            .withoutErrorStreamLine()
            .withExceptionMessage("abend");

    private StopReason() {}
  }
}
