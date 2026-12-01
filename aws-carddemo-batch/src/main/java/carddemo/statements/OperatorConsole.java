package carddemo.statements;

import static carddemo.batch.Console.print;
import static carddemo.batch.FileStatus.END_OF_FILE;
import static carddemo.batch.FileStatus.FILE_NOT_FOUND;
import static carddemo.batch.FileStatus.RECORD_NOT_FOUND;

import carddemo.batch.Abend;
import carddemo.batch.FileStatus;
import carddemo.batch.Stop;

/** What the statement run shows the operator: the start-up lines and, when the run stops, why. */
final class OperatorConsole {

  private OperatorConsole() {}

  /**
   * Prints the job and step the run belongs to and the files the step is given. The lines are
   * fixed text, the same eleven whatever the step is bound to, with two spaces before "null".
   */
  static void printStart() {
    print("Running JCL : CREASTMT Step STEP040 ");
    print("DD Names from TIOT: ");
    print(": STEPLIB  -- valid UCB");
    print(": SYSPRINT --  null UCB");
    print(": SYSOUT   --  null UCB");
    print(": TRNXFILE -- valid UCB");
    print(": XREFFILE -- valid UCB");
    print(": ACCTFILE -- valid UCB");
    print(": CUSTFILE -- valid UCB");
    print(": STMTFILE -- valid UCB");
    print(": HTMLFILE -- valid UCB");
  }

  /**
   * Why the statement run stops before its end. Each reason carries a fixed file status, as
   * {@link Stop#reporting} explains: 35 for a file that is not there, 10 for an empty transaction
   * file, 23 for a missing customer or account. Every reason prints its line, its file status as a
   * return code, and that the program is abending, then ends the run with abend code 0.
   */
  static final class StopReason {
    static final Stop TRANSACTIONS_NOT_OPENED = stop("ERROR OPENING TRNXFILE", FILE_NOT_FOUND);
    // An empty transaction file stops the run: its first read meets the end of the file.
    static final Stop NO_TRANSACTIONS = stop("ERROR READING TRNXFILE", END_OF_FILE);
    static final Stop CARD_CROSS_REFERENCE_NOT_OPENED =
        stop("ERROR OPENING XREFFILE", FILE_NOT_FOUND);
    static final Stop CUSTOMERS_NOT_OPENED = stop("ERROR OPENING CUSTFILE", FILE_NOT_FOUND);
    static final Stop ACCOUNTS_NOT_OPENED = stop("ERROR OPENING ACCTFILE", FILE_NOT_FOUND);
    static final Stop CUSTOMER_NOT_FOUND = stop("ERROR READING CUSTFILE", RECORD_NOT_FOUND);
    static final Stop ACCOUNT_NOT_FOUND = stop("ERROR READING ACCTFILE", RECORD_NOT_FOUND);

    private static Stop stop(String message, FileStatus status) {
      return Stop.printing(
              Abend.NO_CODE, message, "RETURN CODE: " + status.code(), Stop.ABENDING_LINE)
          .withExceptionMessage("user abend U0000");
    }

    private StopReason() {}
  }
}
