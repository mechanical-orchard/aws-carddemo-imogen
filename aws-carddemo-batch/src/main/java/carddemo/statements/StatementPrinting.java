package carddemo.statements;

import carddemo.records.Account;
import carddemo.records.CardCrossReference;
import carddemo.records.Customer;
import carddemo.statements.OperatorConsole.StopReason;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.Program;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.util.List;
import java.util.Optional;

/**
 * Prints a statement for every card in the card cross-reference, in card number order, once as
 * text and once as HTML. {@link Statement} says what a statement contains, and
 * {@link TextStatement} and {@link HtmlStatement} how each file lays it out. Replaces program
 * CBSTM03A, the statement step of job CREASTMT.
 */
final class StatementPrinting implements Program {

  @Override
  public void run(ProgramContext context) throws AbendException {
    OperatorConsole.printStart();
    var statementFiles = StatementFiles.open(context);
    TransactionsByCard transactions = TransactionsByCardFile.open(context).readAll();
    if (transactions.isEmpty()) {
      throw StopReason.NO_TRANSACTIONS.reportAndAbend();
    }
    var cards = CardCrossReferenceFile.open(context);
    var customers = CustomerFile.open(context);
    var accounts = AccountFile.open(context);

    for (Optional<CardCrossReference> next = cards.first(); next.isPresent();
        next = cards.next()) {
      CardCrossReference card = next.orElseThrow();
      Customer customer = customers.find(card.customerNumber())
          .orElseThrow(StopReason.CUSTOMER_NOT_FOUND::reportAndAbend);
      Account account = accounts.find(card.accountNumber())
          .orElseThrow(StopReason.ACCOUNT_NOT_FOUND::reportAndAbend);
      List<CardTransaction> cardTransactions = transactions.madeWith(card.cardNumber());
      print(new Statement(customer, account, cardTransactions), statementFiles);
    }
    // The original prints no end line.
  }

  /**
   * Prints one statement to both files, part by part. The parts alternate between the files in
   * the order the original writes them, and each part is put together just before it is written.
   * So a balance or an amount that cannot be read as a figure (see {@link CardTransaction}) stops
   * the run with every earlier part already written, and nothing after it.
   */
  private static void print(Statement statement, StatementFiles files) {
    files.writeText(TextStatement.opening());
    files.writeHtml(HtmlStatement.opening(statement));
    files.writeHtml(HtmlStatement.heading(statement));
    files.writeText(TextStatement.heading(statement));
    for (CardTransaction transaction : statement.transactions()) {
      Statement.Entry entry = Statement.Entry.of(transaction);
      files.writeText(TextStatement.transactionLine(entry));
      files.writeHtml(HtmlStatement.transactionRow(entry));
    }
    files.writeText(TextStatement.footer(statement));
    files.writeHtml(HtmlStatement.footer());
  }
}
