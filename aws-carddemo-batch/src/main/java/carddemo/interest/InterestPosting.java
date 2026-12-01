package carddemo.interest;

import carddemo.batch.RecordTimestamp;
import carddemo.batch.RecordsInKeyOrder;
import carddemo.batch.Stop;
import carddemo.interest.OperatorConsole.StopReason;
import carddemo.records.Account;
import carddemo.records.AccountNumber;
import carddemo.records.CardNumber;
import carddemo.records.CategoryBalance;
import carddemo.records.TransactionCategory;
import com.mechanicalorchard.imogen.runtime.AbendException;
import com.mechanicalorchard.imogen.runtime.Program;
import com.mechanicalorchard.imogen.runtime.ProgramContext;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.Optional;

/**
 * Charges a month's interest on every category balance, account by account: one interest
 * transaction for each balance charged, and each account's total posted to its balance when the
 * run moves on to the next account or reaches the end of the balances. Replaces program CBACT04C,
 * the one program step of job INTCALC.
 */
final class InterestPosting implements Program {

  /** The job parameter that carries the run date, which begins every transaction id. */
  static final String RUN_DATE_PARAMETER = "PARM";

  private final Clock clock;

  /** A step that reads the date and time from the machine's clock, in its own time zone. */
  InterestPosting() {
    this(Clock.systemDefaultZone());
  }

  /** A step that reads the date and time from the given clock. */
  InterestPosting(Clock clock) {
    this.clock = clock;
  }

  @Override
  public void run(ProgramContext context) throws AbendException {
    OperatorConsole.printStart();
    var files = OpenFiles.open(context);
    var transactionIds = new TransactionIds(context.parameter(RUN_DATE_PARAMETER));

    var current = AccountBeingCharged.beforeFirstAccount();
    for (Optional<CategoryBalance> next = files.balances().next(); next.isPresent();
        next = files.balances().next()) {
      CategoryBalance balance = next.orElseThrow();
      OperatorConsole.printBalance(balance);
      if (!current.isFor(balance.accountNumber())) {
        postInterest(current, files);
        current = startAccount(balance.accountNumber(), files);
      }
      InterestRate rate = rateFor(current.disclosureGroup(), balance.category(), files);
      if (rate.chargesInterest()) {
        BigDecimal interest = rate.monthlyInterestOn(balance.amount());
        current = current.charged(interest);
        // The clock is read again for each interest transaction written.
        files.transactions().write(current.interestTransaction(
            transactionIds.next(), interest, RecordTimestamp.now(context, clock)));
      }
    }
    // An account's interest is posted when the next account begins; the last account's, here.
    postInterest(current, files);
    OperatorConsole.printEnd();
  }

  /**
   * Rewrites the finished account with its interest posted. Before the first account there is no
   * account, so nothing is rewritten.
   */
  private static void postInterest(AccountBeingCharged finished, OpenFiles files)
      throws AbendException {
    Optional<Account> posted = finished.postedAccount();
    if (posted.isPresent()) {
      files.accounts().rewrite(posted.orElseThrow());
    }
  }

  /**
   * Reads the account the next balances belong to, and its card. A missing account, a missing
   * card or a second card stops the run.
   */
  private static AccountBeingCharged startAccount(AccountNumber number, OpenFiles files)
      throws AbendException {
    Account account = files.accounts().find(number)
        .orElseThrow(() -> reportNotFoundAndAbend(number, StopReason.ACCOUNT_NOT_FOUND));
    // The original reports a missing card as an account not found, too.
    CardNumber cardNumber = files.cards().cardNumberOf(number)
        .orElseThrow(() -> reportNotFoundAndAbend(number, StopReason.CARD_NOT_FOUND));
    if (files.cards().hasSecondCard(number)) {
      throw StopReason.SECOND_CARD_FOUND.reportAndAbend();
    }
    return AccountBeingCharged.of(number, account, cardNumber);
  }

  /**
   * Prints that no account was found under the number, then the reason's report and the abend
   * line; returns the exception that ends the step.
   */
  private static AbendException reportNotFoundAndAbend(AccountNumber number, Stop reason) {
    OperatorConsole.printAccountNotFound(number);
    return reason.reportAndAbend();
  }

  /**
   * The rate the account's disclosure group sets for the category. Where the group sets none, the
   * operator is told and the DEFAULT group's rate applies; where that is missing too, the run
   * stops.
   */
  private static InterestRate rateFor(
      String disclosureGroup, TransactionCategory category, OpenFiles files)
      throws AbendException {
    Optional<InterestRate> groupRate =
        files.rates().find(new RateKey(disclosureGroup, category));
    if (groupRate.isPresent()) {
      return groupRate.orElseThrow();
    }
    OperatorConsole.printGroupHasNoRate();
    return files.rates().findInDefaultGroup(category)
        .orElseThrow(StopReason.DEFAULT_RATE_NOT_FOUND::reportAndAbend);
  }

  /** The step's files, opened in this order. */
  private record OpenFiles(
      RecordsInKeyOrder<CategoryBalance> balances,
      CardCrossReferenceFile cards,
      DisclosureGroupFile rates,
      AccountFile accounts,
      InterestTransactionFile transactions) {

    static OpenFiles open(ProgramContext context) throws AbendException {
      return new OpenFiles(
          CategoryBalanceFile.open(context),
          CardCrossReferenceFile.open(context),
          DisclosureGroupFile.open(context),
          AccountFile.open(context),
          InterestTransactionFile.open(context));
    }
  }
}
