package carddemo.transactionreport;

import carddemo.programs.RunResult;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

/**
 * One run of the daily transaction report (CBTRN03C) in the report's own terms: the return code,
 * the lines printed on the console, and the lines of the report file TRANREPT as text.
 *
 * @param returnCode the program's return code; 0 means it finished normally
 * @param printedLines the lines printed on the console, in order
 * @param report the report's lines as written, 133 characters each, in order
 */
record TransactionReportRun(int returnCode, List<String> printedLines, List<String> report) {

  /** The report file the program writes. */
  static final String TRANREPT = "TRANREPT";

  /** The first line every run prints. */
  static final String START = "START OF EXECUTION OF PROGRAM CBTRN03C";

  /** The last line a run that ends normally prints. */
  static final String END = "END OF EXECUTION OF PROGRAM CBTRN03C";

  /** The last line a canceled run prints. */
  static final String ABENDING = "ABENDING PROGRAM";

  /** The third line of each page: the column headings. */
  static final String COLUMN_HEADINGS =
      "Transaction ID   Account ID  Transaction Type   Tran Category"
          + "                      Tran Source            Amount";

  /** The line of dashes under the headings and after each total. */
  static final String DASHES = "-".repeat(133);

  private static final Charset CODE_PAGE_037 = Charset.forName("IBM037");
  private static final int AMOUNT_COLUMN = 97;
  private static final int AMOUNT_WIDTH = 15;
  private static final int TRANSACTION_RECORD_LENGTH = 350;
  private static final int TRANSACTION_ID_LENGTH = 16;

  static TransactionReportRun of(RunResult run) {
    List<String> report =
        run.records(TRANREPT).stream().map(line -> new String(line, CODE_PAGE_037)).toList();
    return new TransactionReportRun(run.returnCode(), run.printedLines(), report);
  }

  /** The report's lines as printed, without the blanks that pad each one to 133 characters. */
  List<String> reportLines() {
    return report.stream().map(String::stripTrailing).toList();
  }

  /**
   * The report, one short entry per line: {@code DALYREPT} for the line naming the report,
   * {@code blank}, {@code headings}, {@code dashes}, the transaction id for a transaction's line,
   * and for a total line its label and amount without spaces ({@code Page Total +1,600.00}).
   */
  List<String> outline() {
    List<String> outline = new ArrayList<>();
    for (String line : report) {
      String text = line.stripTrailing();
      if (text.startsWith("DALYREPT")) {
        outline.add("DALYREPT");
      } else if (text.isEmpty()) {
        outline.add("blank");
      } else if (text.equals(COLUMN_HEADINGS)) {
        outline.add("headings");
      } else if (text.equals(DASHES)) {
        outline.add("dashes");
      } else if (totalLabel(text) != null) {
        outline.add((totalLabel(text) + " " + amountWithoutSpaces(line)).strip());
      } else {
        outline.add(text.substring(0, Math.min(TRANSACTION_ID_LENGTH, text.length())));
      }
    }
    return outline;
  }

  /** The report's transaction lines as printed, without their padding, in order. */
  List<String> transactionLines() {
    List<String> lines = new ArrayList<>();
    List<String> outline = outline();
    for (int i = 0; i < report.size(); i++) {
      if (isTransactionEntry(outline.get(i))) {
        lines.add(report.get(i).stripTrailing());
      }
    }
    return lines;
  }

  /** The report's transaction line at this position, counting from 1. */
  String transactionLine(int position) {
    List<String> lines = transactionLines();
    if (position < 1 || position > lines.size()) {
      throw new AssertionError(
          "the report has no transaction line " + position + "; it has " + lines.size());
    }
    return lines.get(position - 1);
  }

  /** The amount of each Page Total line, as printed but without spaces; empty when blank. */
  List<String> pageTotals() {
    return totals("Page Total");
  }

  /** The amount of each Account Total line, as printed but without spaces; empty when blank. */
  List<String> accountTotals() {
    return totals("Account Total");
  }

  /** The amount of each Grand Total line, as printed but without spaces; empty when blank. */
  List<String> grandTotals() {
    return totals("Grand Total");
  }

  /**
   * The amount column, all 15 characters of it, of each transaction and total line, in report
   * order.
   */
  List<String> amountsAsPrinted() {
    List<String> amounts = new ArrayList<>();
    List<String> outline = outline();
    for (int i = 0; i < report.size(); i++) {
      String line = report.get(i);
      if (isTransactionEntry(outline.get(i)) || totalLabel(line) != null) {
        amounts.add(amountColumn(line));
      }
    }
    return amounts;
  }

  /**
   * The printed lines, with each transaction record shown as {@code record <transaction id>} and
   * the two closing lines that show stored numbers as {@code TRAN-AMT} and {@code WS-PAGE-TOTAL}.
   */
  List<String> printedOutline() {
    List<String> outline = new ArrayList<>();
    for (String line : printedLines) {
      if (line.length() == TRANSACTION_RECORD_LENGTH) {
        outline.add("record " + line.substring(0, TRANSACTION_ID_LENGTH));
      } else if (line.startsWith("TRAN-AMT ")) {
        outline.add("TRAN-AMT");
      } else if (line.startsWith("WS-PAGE-TOTAL")) {
        outline.add("WS-PAGE-TOTAL");
      } else {
        outline.add(line);
      }
    }
    return outline;
  }

  private List<String> totals(String label) {
    return report.stream()
        .filter(line -> label.equals(totalLabel(line)))
        .map(TransactionReportRun::amountWithoutSpaces)
        .toList();
  }

  private static String totalLabel(String line) {
    for (String label : List.of("Page Total", "Account Total", "Grand Total")) {
      if (line.startsWith(label)) {
        return label;
      }
    }
    return null;
  }

  private static boolean isTransactionEntry(String entry) {
    return !List.of("DALYREPT", "blank", "headings", "dashes").contains(entry)
        && totalLabel(entry) == null;
  }

  private static String amountColumn(String line) {
    String padded = line.length() >= AMOUNT_COLUMN + AMOUNT_WIDTH ? line : line + " ".repeat(133);
    return padded.substring(AMOUNT_COLUMN, AMOUNT_COLUMN + AMOUNT_WIDTH);
  }

  private static String amountWithoutSpaces(String line) {
    return amountColumn(line).replace(" ", "");
  }
}
