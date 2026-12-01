package carddemo.customerlisting;

import static carddemo.batch.Console.print;
import static carddemo.batch.Console.printEndOf;
import static carddemo.batch.Console.printStartOf;
import static carddemo.batch.FileStatus.FILE_NOT_FOUND;
import static carddemo.batch.FileStatus.IO_ERROR;

import carddemo.batch.Stop;
import carddemo.records.Customer;

/**
 * What the customer listing shows the operator: its start and end lines, each customer, and the
 * reasons it stops with.
 */
final class OperatorConsole {

  // The program the step replaces, which its start and end lines name.
  private static final String PROGRAM = "CBCUS01C";

  private OperatorConsole() {}

  static void printStart() {
    printStartOf(PROGRAM);
  }

  static void printEnd() {
    printEndOf(PROGRAM);
  }

  /**
   * Prints the customer's whole record as read, then the same line again: the original prints
   * every customer twice. A record that is not 500 bytes long prints at its own length.
   */
  static void printCustomerTwice(Customer customer) {
    String line = customer.recordText();
    print(line);
    print(line);
  }

  /**
   * Why the listing stops before its end, with the line and the file status the operator sees for
   * each: 35 for any failure to open and 30 for any failed read. Every reason ends the run with
   * abend code 999 and writes nothing on the error stream.
   */
  static final class StopReason {
    static final Stop CUSTOMERS_NOT_OPENED =
        Stop.reporting("ERROR OPENING CUSTFILE", FILE_NOT_FOUND).withoutErrorStreamLine();
    static final Stop CUSTOMER_NOT_READ =
        Stop.reporting("ERROR READING CUSTOMER FILE", IO_ERROR).withoutErrorStreamLine();

    private StopReason() {}
  }
}
