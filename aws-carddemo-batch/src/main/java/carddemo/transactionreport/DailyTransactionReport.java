package carddemo.transactionreport;

import carddemo.transactionreport.ReportLine.AccountTotal;
import carddemo.transactionreport.ReportLine.FixedLine;
import carddemo.transactionreport.ReportLine.GrandTotal;
import carddemo.transactionreport.ReportLine.PageTitle;
import carddemo.transactionreport.ReportLine.PageTotal;
import carddemo.transactionreport.ReportLine.TransactionLine;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * The daily transaction report as it is printed, line by line, with the totals it keeps. It
 * decides which lines are printed and in what order, and gives them back to be printed; it reads
 * and writes nothing.
 *
 * <p>The report is printed in pages, each begun with the page headings: a title with the reporting
 * period, a blank line, the column headings and a rule. Each transaction adds its line, and adds
 * its amount to the page total and the account total. An account total closes each card's
 * transactions when the next card begins, so the last card's account total is never printed. A
 * page total and new headings come before a transaction's line when the lines printed so far fill
 * whole pages of 20, and the grand total, the sum of the page totals, closes the report after the
 * last transaction.
 */
final class DailyTransactionReport {

  private static final int PAGE_SIZE = 20;

  private final ReportingPeriod period;
  /** Every line given back so far. */
  private long linesPrinted;
  private ReportTotal pageTotal = ReportTotal.ZERO;
  private ReportTotal accountTotal = ReportTotal.ZERO;
  private ReportTotal grandTotal = ReportTotal.ZERO;

  DailyTransactionReport(ReportingPeriod period) {
    this.period = period;
  }

  /**
   * Closes the card whose transactions were just printed: starts its account total again from zero
   * and gives back the lines to print, its account total and a rule. Before the report's first
   * line there is no card to close, and it gives back none.
   */
  List<ReportLine> closeCard() {
    if (isEmpty()) {
      return List.of();
    }
    List<ReportLine> lines = List.of(new AccountTotal(accountTotal.amount()), FixedLine.RULE);
    accountTotal = ReportTotal.ZERO;
    return counted(lines);
  }

  /**
   * Starts a new page if one is due before the next transaction's line, and gives back the lines
   * to print: the headings before the report's first transaction; after that, whenever the lines
   * printed so far fill whole pages, the page total, a rule and new headings. Otherwise none.
   * Closing a page adds its total to the grand total and starts the page total again from zero.
   *
   * <p>Every line counts, account totals included, and the count is tested only here. So with one
   * card, the headings and the first 16 transactions fill the first page, and the 17th transaction
   * comes after a page total and new headings. But an account total that takes the count from 19
   * to 21 means no page total is printed until the count reaches 40. The first headings leave the
   * count at 4, so the call that prints them never closes a page.
   */
  List<ReportLine> startPageIfDue() {
    if (isEmpty()) {
      return counted(headings());
    }
    if (linesPrinted % PAGE_SIZE != 0) {
      return List.of();
    }
    var lines = new ArrayList<ReportLine>(closePage());
    lines.addAll(headings());
    return counted(List.copyOf(lines));
  }

  /**
   * Adds the transaction's amount to the page total and the account total, and gives back the
   * transaction's line to print. The amount is read here, not when the line is made: an amount that
   * is not a number fails on that read, and any new page's lines must be written first.
   */
  List<ReportLine> addTransaction(TransactionLine line) {
    BigDecimal amount = line.transaction().amount();
    pageTotal = pageTotal.plus(amount);
    accountTotal = accountTotal.plus(amount);
    return counted(List.of(line));
  }

  /** The page total so far. */
  ReportTotal pageTotal() {
    return pageTotal;
  }

  /**
   * Finishes the report and gives back its closing lines to print: the last page total, a rule and
   * the grand total. First the last transaction's amount is added to the page total once more, as
   * the original does. So both closing totals count it twice: a report of one transaction of
   * 100.00 closes with a page total and a grand total of +200.00.
   */
  List<ReportLine> finish(BigDecimal lastAmount) {
    // The original adds the amount to the account total too, but no account total is printed after
    // this, so only the page total takes it.
    pageTotal = pageTotal.plus(lastAmount);
    var lines = new ArrayList<ReportLine>(closePage());
    lines.add(new GrandTotal(grandTotal.amount()));
    return counted(List.copyOf(lines));
  }

  /** Whether nothing has been printed yet. */
  private boolean isEmpty() {
    return linesPrinted == 0;
  }

  private List<ReportLine> headings() {
    return List.of(new PageTitle(period), FixedLine.BLANK_LINE, FixedLine.COLUMN_HEADINGS,
        FixedLine.RULE);
  }

  /** Gives the page's total and a rule, adds the total to the grand total and starts it again. */
  private List<ReportLine> closePage() {
    List<ReportLine> lines = List.of(new PageTotal(pageTotal.amount()), FixedLine.RULE);
    grandTotal = grandTotal.plus(pageTotal.amount());
    pageTotal = ReportTotal.ZERO;
    return lines;
  }

  private List<ReportLine> counted(List<ReportLine> lines) {
    linesPrinted += lines.size();
    return lines;
  }
}
