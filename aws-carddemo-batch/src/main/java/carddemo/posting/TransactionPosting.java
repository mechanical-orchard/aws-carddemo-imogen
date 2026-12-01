package carddemo.posting;

import carddemo.batch.RecordTimestamp;
import carddemo.records.Account;
import carddemo.records.AccountNumber;
import carddemo.records.CategoryBalance;
import carddemo.records.CategoryBalanceKey;
import carddemo.records.Transaction;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.Program;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.time.Clock;
import java.util.Optional;

/**
 * Posts the day's card transactions, in the order the daily file holds them. A transaction whose
 * card is on file and whose account accepts it is added to the account's balance in its category
 * and to the account itself, then filed in the transaction file; any other is filed among the
 * day's rejects with its reason. The step ends with return code 4 when it rejected any
 * transaction. Replaces program CBTRN02C, the one program step of job POSTTRAN.
 */
final class TransactionPosting implements Program {

  private final Clock clock;

  /** A step that reads the date and time from the machine's clock, in its own time zone. */
  TransactionPosting() {
    this(Clock.systemDefaultZone());
  }

  /** A step that reads the date and time from the given clock. */
  TransactionPosting(Clock clock) {
    this.clock = clock;
  }

  @Override
  public void run(ProgramContext context) throws AbendException {
    OperatorConsole.printStart();
    var files = OpenFiles.open(context);

    var totals = new PostingTotals();
    for (Optional<Transaction> next = files.dailyTransactions().next(); next.isPresent();
        next = files.dailyTransactions().next()) {
      Verdict verdict = check(next.orElseThrow(), files);
      switch (verdict) {
        case AcceptedTransaction accepted -> post(accepted, files, context);
        case Rejection rejection -> files.rejects().write(rejection);
      }
      totals.count(verdict);
    }
    OperatorConsole.printTotals(totals);
    context.setReturnCode(totals.returnCode());
    OperatorConsole.printEnd();
  }

  /**
   * Checks a transaction before it is posted: its card must be on file, the card's account must
   * exist, and the account must have the credit for the amount and must not have expired before
   * the transaction arose. The account is looked up only for a card on file, and checked only
   * once it is found.
   */
  private static Verdict check(Transaction transaction, OpenFiles files) throws AbendException {
    Optional<AccountNumber> accountNumber =
        files.cards().accountNumberOf(transaction.cardNumber());
    if (accountNumber.isEmpty()) {
      return new Rejection(transaction, RejectReason.CARD_NOT_FOUND);
    }
    Optional<Account> account = files.accounts().find(accountNumber.orElseThrow());
    if (account.isEmpty()) {
      return new Rejection(transaction, RejectReason.ACCOUNT_NOT_FOUND);
    }
    return Verdict.of(transaction, account.orElseThrow());
  }

  /**
   * Posts an accepted transaction: to the account's balance in its category, then to the
   * account, then into the transaction file, stamped with the time the clock gives as it is
   * filed. The transaction's record is made only after both updates, so a merchant id that is
   * not a number stops the run after them.
   */
  private void post(
      AcceptedTransaction accepted, OpenFiles files, ProgramContext context)
      throws AbendException {
    addToCategoryBalance(accepted, files);
    files.accounts().rewriteIgnoringFailure(accepted.postedAccount());
    files.postedTransactions().write(accepted.transaction(), RecordTimestamp.now(context, clock));
  }

  /**
   * Adds the transaction's amount to the account's balance in its category. The account's first
   * transaction in a category opens that balance with its amount, and the operator is told.
   */
  private static void addToCategoryBalance(AcceptedTransaction accepted, OpenFiles files)
      throws AbendException {
    CategoryBalanceKey key = accepted.categoryBalanceKey();
    Optional<CategoryBalance> balance = files.balances().find(key);
    if (balance.isPresent()) {
      files.balances().rewrite(accepted.addedTo(balance.orElseThrow()));
    } else {
      OperatorConsole.printCategoryBalanceNotFound(key);
      files.balances().write(accepted.newCategoryBalance());
    }
  }

  /** The step's files, opened in this order. */
  private record OpenFiles(
      DailyTransactionFile dailyTransactions,
      PostedTransactionFile postedTransactions,
      CardCrossReferenceFile cards,
      RejectFile rejects,
      AccountFile accounts,
      CategoryBalanceFile balances) {

    static OpenFiles open(ProgramContext context) throws AbendException {
      return new OpenFiles(
          DailyTransactionFile.open(context),
          PostedTransactionFile.open(context),
          CardCrossReferenceFile.open(context),
          RejectFile.open(context),
          AccountFile.open(context),
          CategoryBalanceFile.open(context));
    }
  }
}
