package carddemo.transactionreport;

import carddemo.records.CardNumber;
import carddemo.records.Transaction;
import carddemo.transactionreport.ReportLine.TransactionLine;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.Program;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.Optional;

/**
 * Prints the daily transaction report: a line for each transaction processed within the reporting
 * period, in the order of the daily transaction file, which is sorted by card, with the page,
 * account and grand totals that {@link DailyTransactionReport} keeps. A transaction outside the
 * period ends the report there, without closing totals; an empty file leaves the report empty
 * unless the period includes a blank date; and a transaction whose card, type or category is not
 * on file stops the run. Replaces program CBTRN03C, the report step of job TRANREPT.
 */
final class TransactionReporting implements Program {

  @Override
  public void run(ProgramContext context) throws AbendException {
    OperatorConsole.printStart();
    var files = OpenFiles.open(context);

    // Without a reporting period no transaction is read and the report is left empty.
    Optional<ReportingPeriod> reportingPeriod = files.dateParameters().reportingPeriod();
    if (reportingPeriod.isPresent()) {
      ReportingPeriod period = reportingPeriod.orElseThrow();
      OperatorConsole.printReportingPeriod(period);
      printReport(period, files);
    }
    OperatorConsole.printEnd();
  }

  /**
   * Prints a line for each transaction, in the order of the file, then the closing totals at the
   * end of the file. The first transaction outside the period ends the report there, without
   * closing totals.
   */
  private static void printReport(ReportingPeriod period, OpenFiles files)
      throws AbendException {
    ReportFile reportFile = files.reportFile();
    var report = new DailyTransactionReport(period);
    var card = CardGroup.beforeFirstCard();
    Transaction last = Transaction.empty();
    for (Optional<Transaction> next = files.transactions().next(); next.isPresent();
        next = files.transactions().next()) {
      Transaction transaction = next.orElseThrow();
      if (!period.includes(transaction)) {
        return;
      }
      OperatorConsole.printTransaction(transaction);
      if (!card.isFor(transaction.cardNumber())) {
        reportFile.write(report.closeCard());
        card = cardGroupOf(transaction.cardNumber(), files);
      }
      TransactionLine line = lineFor(transaction, card, files);
      reportFile.write(report.startPageIfDue());
      reportFile.write(report.addTransaction(line));
      last = transaction;
    }
    // The original checks the period once more at the end of the file, against the last
    // transaction read. With no transaction read, the check is made against a blank date, so an
    // empty file closes with totals only when the period includes a blank date.
    if (period.includes(last)) {
      OperatorConsole.printClosingAmounts(last, report.pageTotal());
      reportFile.write(report.finish(last.amount()));
    }
  }

  /** The group of the card's transactions, with the cross-reference record found for the card. */
  private static CardGroup cardGroupOf(CardNumber cardNumber, OpenFiles files)
      throws AbendException {
    return new CardGroup(cardNumber, files.cards().crossReferenceOf(cardNumber));
  }

  /**
   * The transaction's line, with the descriptions of its type and its category. The type is
   * looked up before the category code is read, so a type that is not on file stops the run
   * before an unreadable category code can fail it.
   */
  private static TransactionLine lineFor(Transaction transaction, CardGroup card, OpenFiles files)
      throws AbendException {
    String typeDescription = files.types().descriptionOf(transaction.typeCode());
    String categoryDescription = files.categories().descriptionOf(transaction.category());
    return new TransactionLine(
        transaction, card.crossReference(), typeDescription, categoryDescription);
  }

  /** The step's files, opened in this order. */
  private record OpenFiles(
      SortedTransactionFile transactions,
      ReportFile reportFile,
      CardCrossReferenceFile cards,
      TransactionTypeFile types,
      TransactionCategoryFile categories,
      DateParameterFile dateParameters) {

    static OpenFiles open(ProgramContext context) throws AbendException {
      return new OpenFiles(
          SortedTransactionFile.open(context),
          ReportFile.open(context),
          CardCrossReferenceFile.open(context),
          TransactionTypeFile.open(context),
          TransactionCategoryFile.open(context),
          DateParameterFile.open(context));
    }
  }
}
