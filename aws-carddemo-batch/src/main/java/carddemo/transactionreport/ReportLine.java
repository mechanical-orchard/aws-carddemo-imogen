package carddemo.transactionreport;

import carddemo.records.CardCrossReference;
import carddemo.records.Transaction;
import java.math.BigDecimal;

/**
 * One line of the daily transaction report. {@link DailyTransactionReport} decides which lines are
 * printed and in what order; {@link ReportFile} prints each one as it reads on paper.
 */
sealed interface ReportLine {

  /** The first line of every page: the report's name and title, and the reporting period. */
  record PageTitle(ReportingPeriod period) implements ReportLine {}

  /** A line that reads the same wherever it is printed. */
  enum FixedLine implements ReportLine {
    /** A line of spaces, between the title and the column headings. */
    BLANK_LINE,
    /** The names of the columns, under the title. */
    COLUMN_HEADINGS,
    /** A line of dashes, under the column headings and under each page and account total. */
    RULE
  }

  /**
   * One transaction's line: its id, its card's account, its type and its category with their
   * descriptions, its source and its amount.
   */
  record TransactionLine(Transaction transaction, CardCrossReference crossReference,
      String typeDescription, String categoryDescription) implements ReportLine {}

  /** The total that closes a page, as {@link DailyTransactionReport} keeps it. */
  record PageTotal(BigDecimal amount) implements ReportLine {}

  /** The total of one card's amounts, printed when the next card begins. */
  record AccountTotal(BigDecimal amount) implements ReportLine {}

  /** The sum of the page totals, printed at most once, last. */
  record GrandTotal(BigDecimal amount) implements ReportLine {}
}
